// OPS-02: o workflow de keepalive chama a API e o front a cada 10 minutos, das 7h às 22h de Brasília.
// Lê o YAML como texto: o formato é fixo e evita dependência de parser só para isto.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

const yml = readFileSync(new URL('../.github/workflows/keepalive.yml', import.meta.url), 'utf8');

// O cron do GitHub roda em UTC. Brasília é UTC-3 sem horário de verão: 07:00 é 10 UTC e 21:50 é 00:50 UTC.
test('OPS-02: keepalive agendado a cada 10 minutos das 7h às 22h de Brasília', () => {
  assert.match(yml, /schedule:\s*\n\s*- cron: '\*\/10 10-23,0 \* \* \*'/);
});

test('OPS-02: keepalive chama /api/ping da API', () => {
  assert.match(yml, /curl [^\n]*"\$\{\{ vars\.API_URL \}\}\/api\/ping"/);
});

test('OPS-02: keepalive chama a URL do front na Vercel', () => {
  assert.match(yml, /curl [^\n]*"\$\{\{ vars\.FRONTEND_URL \}\}"/);
});
