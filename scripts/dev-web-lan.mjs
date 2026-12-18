#!/usr/bin/env node
// Sobe o front acessível na rede local (celular na mesma Wi-Fi).
// A API é chamada pela mesma origem e o proxy do Vite repassa /api para localhost:8080.
import { spawn } from 'node:child_process';
import { networkInterfaces } from 'node:os';

// Ignora adaptadores virtuais (vEthernet do Hyper-V e do WSL).
const ip = Object.entries(networkInterfaces())
  .filter(([name]) => !/vEthernet|WSL|VirtualBox|VMware/i.test(name))
  .flatMap(([, addrs]) => addrs)
  .find((a) => a.family === 'IPv4' && !a.internal)?.address;
if (!ip) {
  console.error('Nenhum IP de rede local encontrado. Conecte o PC à rede local.');
  process.exit(1);
}
console.log(`\nNo celular, abra: http://${ip}:5173\n`);
spawn('npx vite --host 0.0.0.0 --port 5173 --strictPort', {
  cwd: new URL('../frontend/', import.meta.url),
  shell: true,
  stdio: 'inherit',
  env: { ...process.env, VITE_API_URL: `http://${ip}:5173` },
}).on('exit', (code) => process.exit(code ?? 0));
