// SEC-03: cabeçalhos de segurança do front na Vercel.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

const config = JSON.parse(readFileSync(new URL('../frontend/vercel.json', import.meta.url), 'utf8'));
const all = config.headers.find((h) => h.source === '/(.*)');
const header = (key) => all?.headers.find((h) => h.key === key)?.value;

test('SEC-03: CSP só carrega scripts do próprio site e bloqueia iframes', () => {
  const csp = header('Content-Security-Policy');
  assert.match(csp, /script-src 'self'(;|$)/);
  assert.doesNotMatch(csp, /unsafe-inline|unsafe-eval/);
  assert.match(csp, /frame-ancestors 'none'/);
  assert.match(csp, /object-src 'none'/);
});

test('SEC-03: CSP libera só a API do Spendy no Render em connect-src', () => {
  const csp = header('Content-Security-Policy');
  assert.match(csp, /connect-src 'self' https:\/\/spendy-api-u38i\.onrender\.com;/);
  assert.doesNotMatch(csp, /\*\.onrender/);
});

test('SEC-03: anti-iframe, nosniff e referrer definidos', () => {
  assert.equal(header('X-Frame-Options'), 'DENY');
  assert.equal(header('X-Content-Type-Options'), 'nosniff');
  assert.equal(header('Referrer-Policy'), 'strict-origin-when-cross-origin');
});
