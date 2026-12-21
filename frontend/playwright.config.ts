import { defineConfig } from '@playwright/test';

if (process.env['NFR_E2E_ALLOW_LOCAL'] !== 'true') {
  throw new Error(
    'Browser tests require the explicitly enabled disposable local fixture environment',
  );
}

export default defineConfig({
  testDir: './e2e',
  testMatch: '*.spec.ts',
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 30_000,
  outputDir: '.angular/nfr-e2e-results',
  reporter: [['list'], ['json', { outputFile: '.angular/nfr-e2e-report.json' }]],
  use: {
    baseURL: 'http://127.0.0.1:14200',
    channel: process.env['GITHUB_ACTIONS'] === 'true' ? 'chrome' : 'msedge',
    headless: true,
    trace: 'off',
    screenshot: 'only-on-failure',
    video: 'off',
  },
  projects: [
    { name: 'desktop-edge', use: { viewport: { width: 1366, height: 768 } } },
    {
      name: 'mobile-edge',
      use: { viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true },
    },
  ],
});
