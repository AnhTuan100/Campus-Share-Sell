// Local-only SSR/API test proxy. Never uses a caller-supplied backend destination.
import http from 'node:http';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

if (process.env.NFR_E2E_ALLOW_LOCAL !== 'true') throw new Error('Disposable test environment required');
process.env.NG_ALLOWED_HOSTS = '127.0.0.1';
process.env.API_INTERNAL_URL = 'http://127.0.0.1:18080/api';
const { reqHandler } = await import(pathToFileURL(resolve('dist/frontend/server/server.mjs')).href);

http.createServer((request, response) => {
  if (!request.url?.startsWith('/api/')) return reqHandler(request, response);
  const upstream = http.request({ hostname: '127.0.0.1', port: 18080,
    path: request.url, method: request.method, headers: request.headers }, result => {
    response.writeHead(result.statusCode ?? 502, result.headers);
    result.pipe(response);
  });
  upstream.setTimeout(15_000, () => upstream.destroy());
  upstream.on('error', () => {
    if (!response.headersSent) response.writeHead(502, { 'Content-Type': 'application/json' });
    response.end('{"message":"Local test backend unavailable"}');
  });
  request.pipe(upstream);
}).listen(14200, '127.0.0.1', () => console.log('Local SSR/API test proxy ready'));
