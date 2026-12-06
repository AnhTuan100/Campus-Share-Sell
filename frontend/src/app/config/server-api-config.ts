// Server-only configuration: never derive a backend destination from request headers.
export function resolveServerApiBaseUrl(value: string | undefined): string {
  const configured = value ?? 'http://127.0.0.1:8080/api';
  let url: URL;
  try { url = new URL(configured); }
  catch { throw new Error('API_INTERNAL_URL must be an absolute HTTP(S) URL ending in /api'); }
  if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password ||
      url.href.includes('?') || url.href.includes('#') || !/^\/(?:.*\/)?api\/?$/.test(url.pathname)) {
    throw new Error('API_INTERNAL_URL must be an absolute HTTP(S) URL ending in /api without credentials, query or fragment');
  }
  return url.href.replace(/\/$/, '');
}
