#!/usr/bin/env node
// Sobe a API local com o Postgres persistente do backend/compose.yaml (porta 5433, volume spendy-pgdata).
// Os dados sobrevivem a reinícios. Uso: node scripts/dev-api.mjs
import { spawnSync } from 'node:child_process';

const backend = new URL('../backend/', import.meta.url);
const run = (cmd, env) => {
  const r = spawnSync(cmd, { cwd: backend, shell: true, stdio: 'inherit', env: { ...process.env, ...env } });
  if (r.status !== 0) process.exit(r.status ?? 1);
};

run('docker compose up -d --wait');

const mvn = process.platform === 'win32' ? '.\\mvnw.cmd' : './mvnw';
run(`${mvn} -q spring-boot:run`, {
  DATABASE_URL: 'jdbc:postgresql://localhost:5433/gastos',
  DATABASE_USERNAME: 'gastos',
  DATABASE_PASSWORD: 'gastos',
  // Segredo só de desenvolvimento: fixo para o login continuar válido entre reinícios.
  JWT_SECRET: process.env.JWT_SECRET ?? 'segredo-local-de-desenvolvimento-com-32+bytes',
  // Sem ALLOWED_EMAILS o cadastro fica fechado; no banco local qualquer e-mail pode criar conta.
  ALLOWED_EMAILS: process.env.ALLOWED_EMAILS ?? '*',
});
