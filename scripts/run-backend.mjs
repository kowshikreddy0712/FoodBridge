import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const root = path.dirname(fileURLToPath(import.meta.url));
const isWindows = process.platform === 'win32';
const wrapper = isWindows ? 'mvnw.cmd' : './mvnw';
const env = { ...process.env };
if (!env.SPRING_PROFILES_ACTIVE) env.SPRING_PROFILES_ACTIVE = 'dev';
const rootEnvImport = 'optional:file:../.env[.properties]';
env.SPRING_CONFIG_IMPORT = env.SPRING_CONFIG_IMPORT
  ? `${env.SPRING_CONFIG_IMPORT},${rootEnvImport}`
  : rootEnvImport;
const backend = spawn(wrapper, ['spring-boot:run'], {
  cwd: path.join(root, '../backend'),
  env,
  stdio: 'inherit',
  shell: isWindows,
});

backend.on('error', (error) => {
  console.error(`Could not start the Spring Boot backend: ${error.message}`);
  process.exitCode = 1;
});

backend.on('exit', (code, signal) => {
  if (signal) {
    process.kill(process.pid, signal);
    return;
  }
  process.exitCode = code ?? 1;
});

for (const signal of ['SIGINT', 'SIGTERM']) {
  process.on(signal, () => backend.kill(signal));
}
