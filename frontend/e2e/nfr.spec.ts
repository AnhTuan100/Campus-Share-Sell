import { expect, test, type BrowserContext, type Page } from '@playwright/test';

const password = 'Synthetic-local-only-password-789';

function applicationResponse(page: Page, path: string, method: string) {
  return page.waitForResponse(async response => {
    if (!response.url().endsWith(path) || response.request().method() !== method) return false;
    if (response.status() !== 403) return true;
    // The client refreshes CSRF once; this rejection occurs before the business mutation.
    try { return (await response.json()).code !== 'CSRF_INVALID'; }
    catch { return true; }
  });
}

async function constrainNetwork(context: BrowserContext): Promise<void> {
  await context.route('**/*', route => {
    const url = new URL(route.request().url());
    const local = url.origin === 'http://127.0.0.1:14200';
    const staticResource = ['cdn.jsdelivr.net', 'fonts.googleapis.com', 'fonts.gstatic.com'].includes(url.hostname)
      && ['stylesheet', 'font'].includes(route.request().resourceType());
    return local || staticResource ? route.continue() : route.abort();
  });
}

async function login(page: Page, username: string): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Tài khoản', { exact: true }).fill(username);
  await page.getByLabel('Mật khẩu', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page).toHaveURL('http://127.0.0.1:14200/');
  await expect.poll(async () => (await page.request.get('/api/auth/session')).status()).toBe(200);
  const cookie = (await page.context().cookies()).find(cookie => cookie.name === 'CAMPUS_SESSION');
  expect(cookie?.httpOnly).toBe(true);
  expect(cookie?.sameSite).toBe('Lax');
  await expect.poll(() => page.evaluate(() => localStorage.getItem('token'))).toBeNull();
}

async function openMenu(page: Page): Promise<void> {
  const toggle = page.getByRole('button', { name: 'Mở hoặc đóng menu điều hướng' });
  if (await toggle.isVisible() && await toggle.getAttribute('aria-expanded') !== 'true') await toggle.click();
}

const runtimeErrors = new WeakMap<Page, string[]>();
test.beforeEach(async ({ context, page }) => {
  const errors: string[] = [];
  runtimeErrors.set(page, errors);
  page.on('pageerror', error => errors.push(error.name + ': ' + error.message));
  page.on('console', message => {
    if (message.type() === 'error' && /NG\d{4}|Hydration/i.test(message.text())) errors.push(message.text());
  });
  await constrainNetwork(context);
});
test.afterEach(async ({ page }) => expect(runtimeErrors.get(page)).toEqual([]));

test('register, login and logout through the actual browser UI', async ({ page }) => {
  const suffix = Math.random().toString(36).slice(2, 10);
  const username = `browser_${suffix}`;
  await page.goto('/register');
  await page.getByLabel('Tài khoản', { exact: true }).fill(username);
  await page.getByLabel('Mật khẩu', { exact: true }).fill(password);
  await page.getByLabel('Họ và tên', { exact: true }).fill('Synthetic browser user');
  await page.getByLabel('Số điện thoại', { exact: true }).fill('0900000000');
  await page.getByLabel('Email', { exact: true }).fill(`${suffix}@example.invalid`);
  await page.getByRole('button', { name: 'Đăng ký ngay', exact: true }).click();
  await expect(page).toHaveURL(/\/login$/);
  await login(page, username);
  const session = (await page.context().cookies()).find(cookie => cookie.name === 'CAMPUS_SESSION');
  const metadata = await (await page.request.get('/api/auth/session')).json();
  expect(metadata.token).toBeUndefined();
  await page.reload();
  await openMenu(page);
  await expect(page.getByRole('button', { name: 'Đăng xuất', exact: true })).toBeVisible();
  const denied = await page.request.post('/api/auth/logout', { data: {} });
  expect(denied.status()).toBe(403); // Browser cookie alone cannot authorize a mutation without CSRF.
  await openMenu(page);
  await page.getByRole('button', { name: 'Đăng xuất', exact: true }).click();
  await expect.poll(() => page.evaluate(() => localStorage.getItem('token'))).toBeNull();
  await expect.poll(async () => (await page.request.get('/api/auth/session')).status()).toBe(401);
  const replay = await page.request.get('/api/auth/session', {
    headers: { Cookie: `CAMPUS_SESSION=${session?.value}` },
  });
  expect(replay.status()).toBe(401);
});

test('unknown-account and wrong-password messages match', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('Tài khoản', { exact: true }).fill('nonexistent_browser_account');
  await page.getByLabel('Mật khẩu', { exact: true }).fill('wrong-test-password');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page.getByRole('alert')).toHaveText('Thông tin đăng nhập không chính xác');
  await page.getByLabel('Tài khoản', { exact: true }).fill('nfr_user_1');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page.getByRole('alert')).toHaveText('Thông tin đăng nhập không chính xác');
});

test('product paging, search and detail navigation use real API data', async ({ page }, testInfo) => {
  const html = await page.request.get('/');
  expect(html.status()).toBe(200);
  expect(await html.text()).toMatch(/<h1[^>]*id="campus-hero-title"[^>]*>Đồ bạn không dùng nữa,/);
  const started = Date.now();
  await page.goto('/');
  const cards = page.locator('app-san-pham-list .product-card');
  await expect(cards).toHaveCount(12);
  console.log('Home navigation through 12 product cards (ms)', Date.now() - started);
  const firstTitle = await cards.first().locator('.card-title').textContent();
  await page.getByRole('button', { name: 'Trang sau', exact: true }).click();
  await expect(cards.first().locator('.card-title')).not.toHaveText(firstTitle ?? '');
  await page.getByRole('textbox', { name: 'Tìm kiếm sản phẩm' }).fill('no-match-synthetic-browser');
  await page.getByRole('button', { name: 'Tìm kiếm', exact: true }).click();
  await expect(page.getByRole('status').filter({ hasText: 'Không tìm thấy sản phẩm phù hợp' })).toBeVisible();
  await page.goto('/san-pham/10000');
  await expect(page.getByRole('heading', { name: 'Synthetic product 10000', exact: true })).toBeVisible();
  const photo = page.getByRole('img', { name: 'Synthetic product 10000', exact: true });
  await expect(photo).toHaveAttribute('src', '/assets/images/default-product.svg');
  await expect.poll(() => photo.evaluate(node => (node as HTMLImageElement).naturalWidth)).toBeGreaterThan(0);
  await page.screenshot({ path: `.angular/nfr-detail-${testInfo.project.name}.png`, fullPage: true });
});

test('chat sending works and another buyer is denied access', async ({ page, browser }) => {
  await login(page, 'nfr_user_1');
  await page.goto('/san-pham/10000');
  await expect(page.getByRole('button', { name: 'Sửa bài đăng', exact: false })).toHaveCount(0);
  await page.getByRole('button', { name: 'Chat với người bán' }).click();
  await expect(page).toHaveURL(/\/chat\/\d+$/);
  const roomPath = new URL(page.url()).pathname;
  const message = `Synthetic browser message ${Math.random().toString(36).slice(2, 8)}`;
  await page.getByLabel('Tin nhắn', { exact: true }).fill(message);
  await page.getByRole('button', { name: 'Gửi', exact: true }).click();
  await expect(page.locator('.message-bubble').filter({ hasText: message })).toBeVisible();
  const other = await browser.newContext({ baseURL: 'http://127.0.0.1:14200' });
  try {
    await constrainNetwork(other);
    const stranger = await other.newPage();
    await login(stranger, 'nfr_user_2');
    await stranger.goto(roomPath);
    await expect(stranger.getByRole('alert')).toContainText('không có quyền');
    await expect(stranger.locator('.message-bubble')).toHaveCount(0);
  } finally { await other.close(); }
});

test('viewport fits and mobile menu supports keyboard Escape', async ({ page }, testInfo) => {
  await page.goto('/');
  await expect(page.locator('app-san-pham-list .product-card')).toHaveCount(12);
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1)).toBe(true);
  if (testInfo.project.name === 'mobile-edge') {
    const toggle = page.getByRole('button', { name: 'Mở hoặc đóng menu điều hướng' });
    await toggle.click();
    await expect(toggle).toHaveAttribute('aria-expanded', 'true');
    await page.locator('#navbarNav a').first().focus();
    await page.keyboard.press('Escape');
    await expect(toggle).toHaveAttribute('aria-expanded', 'false');
    await expect(toggle).toBeFocused();
  }
  await page.screenshot({ path: `.angular/nfr-${testInfo.project.name}.png`, fullPage: true });
});

test('image upload rejects disguised files and recovers from unavailable storage without losing the product', async ({ page }) => {
  const png = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP4z8AAAAMBAQDJ/pLvAAAAAElFTkSuQmCC', 'base64');
  await login(page, 'nfr_user_0');
  await page.getByLabel('Tiêu đề bài viết', { exact: true }).fill('Synthetic upload test');
  await page.getByLabel('Giá (VNĐ)', { exact: true }).fill('100000');
  await page.getByLabel('Danh mục', { exact: true }).selectOption({ label: 'Synthetic load category' });
  const image = page.getByLabel('Ảnh sản phẩm', { exact: true });
  await image.setInputFiles({ name: 'bad.svg', mimeType: 'image/svg+xml', buffer: Buffer.from('<svg/>') });
  await expect(image).toHaveAttribute('aria-invalid', 'true');
  await expect(page.getByRole('alert')).toContainText('JPEG');
  await image.setInputFiles({ name: 'claimed.jpg', mimeType: 'image/jpeg', buffer: Buffer.from('not an image') });
  const invalid = applicationResponse(page, '/api/san-pham', 'POST');
  await page.getByRole('button', { name: 'Đăng bài ngay', exact: true }).click();
  expect((await invalid).status()).toBe(415);
  await expect(page.getByRole('alert')).toContainText('JPEG');
  await image.setInputFiles({ name: 'valid.png', mimeType: 'image/png', buffer: png });
  const unavailable = applicationResponse(page, '/api/san-pham', 'POST');
  await page.getByRole('button', { name: 'Đăng bài ngay', exact: true }).click();
  expect((await unavailable).status()).toBe(503);
  await expect(page.getByRole('alert')).toContainText('Vui lòng thử lại');
  await expect(page.getByRole('button', { name: 'Đăng bài ngay', exact: true })).toBeEnabled();

  await page.goto('/san-pham/10000');
  await page.getByRole('button', { name: 'Sửa bài đăng', exact: true }).click();
  const replacement = page.getByLabel('Ảnh sản phẩm mới', { exact: true });
  await replacement.setInputFiles({ name: 'bad.svg', mimeType: 'image/svg+xml', buffer: Buffer.from('<svg/>') });
  await expect(replacement).toHaveAttribute('aria-invalid', 'true');
  await page.getByRole('button', { name: 'Giữ ảnh hiện tại', exact: true }).click();
  await expect(replacement).toHaveValue('');
  await replacement.setInputFiles({ name: 'valid.png', mimeType: 'image/png', buffer: png });
  const update = applicationResponse(page, '/api/san-pham/10000', 'PUT');
  await page.getByRole('button', { name: 'Lưu thay đổi', exact: true }).click();
  expect((await update).status()).toBe(503);
  await expect(page.getByRole('alert')).toContainText('Vui lòng thử lại');
  await expect(page.getByRole('button', { name: 'Lưu thay đổi', exact: true })).toBeEnabled();
});

test('chat pages old history within a bounded window then resumes latest with the draft intact', async ({ page, browser }) => {
  await login(page, 'nfr_user_1');
  await page.goto('/san-pham/1'); // Fixture user 1 owns the existing conversation for product 1.
  await page.getByRole('button', { name: 'Chat với người bán', exact: true }).click();
  await expect(page).toHaveURL(/\/chat\/\d+$/);
  const room = Number(new URL(page.url()).pathname.split('/').pop());
  const rows = page.locator('.message-row');
  await expect(rows).toHaveCount(50);
  await page.getByLabel('Tin nhắn', { exact: true }).fill('Draft kept during history navigation');
  for (let index = 0; index < 10; index++) {
    const oldest = await rows.first().getAttribute('data-message-id');
    await page.getByRole('button', { name: 'Xem tin cũ', exact: true }).click();
    await expect(rows.first()).not.toHaveAttribute('data-message-id', oldest ?? '');
  }
  await expect(rows).toHaveCount(500);
  await expect(page.getByLabel('Tin nhắn', { exact: true })).toBeDisabled();
  await expect(page.getByRole('status')).toContainText('Đang xem lịch sử');
  const peer = await browser.newContext({ baseURL: 'http://127.0.0.1:14200' });
  const message = `Synthetic peer history test ${Math.random().toString(36).slice(2, 8)}`;
  try {
    await constrainNetwork(peer);
    const seller = await peer.newPage(); await login(seller, 'nfr_user_0');
    const csrf = await (await seller.request.get('/api/auth/csrf')).json();
    const sent = await seller.request.post('/api/tin-nhan', {
      headers: { 'X-XSRF-TOKEN': csrf.token }, data: { phongChatId: room, loaiTinNhan: 'TEXT', noiDung: message },
    });
    expect(sent.status()).toBe(200);
    await expect(page.locator('.message-bubble').filter({ hasText: message })).toHaveCount(0);
    await page.getByRole('button', { name: 'Về tin mới nhất', exact: true }).click();
    await expect(rows).toHaveCount(50);
    await expect(page.locator('.message-bubble').filter({ hasText: message })).toBeVisible();
    await expect(page.getByLabel('Tin nhắn', { exact: true })).toHaveValue('Draft kept during history navigation');
    await expect(page.getByLabel('Tin nhắn', { exact: true })).toBeEnabled();
    await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
  } finally { await peer.close(); }
});
