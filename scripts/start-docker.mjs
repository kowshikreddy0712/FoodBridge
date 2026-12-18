import { execFile, spawn } from 'node:child_process';
import { existsSync } from 'node:fs';
import { promisify } from 'node:util';
import path from 'node:path';

const execFileAsync = promisify(execFile);
const startupTimeoutMs = 180_000;
const pollIntervalMs = 2_000;

async function dockerIsReady() {
  try {
    await execFileAsync('docker', ['info', '--format', '{{.ServerVersion}}'], {
      timeout: 5_000,
      windowsHide: true,
    });
    return true;
  } catch {
    return false;
  }
}

function findDockerDesktop() {
  if (process.platform !== 'win32') return null;
  const candidates = [
    path.join(process.env.LOCALAPPDATA || '', 'Programs', 'DockerDesktop', 'Docker Desktop.exe'),
    path.join(process.env.ProgramFiles || 'C:\\Program Files', 'Docker', 'Docker', 'Docker Desktop.exe'),
  ];
  return candidates.find((candidate) => existsSync(candidate)) || null;
}

async function startDockerDesktop(executable) {
  return new Promise((resolve, reject) => {
    const desktop = spawn(executable, [], {
      detached: true,
      stdio: 'ignore',
      windowsHide: true,
    });
    desktop.once('error', reject);
    desktop.once('spawn', () => {
      desktop.unref();
      resolve();
    });
  });
}

if (await dockerIsReady()) {
  console.log('Docker engine is ready.');
  process.exit(0);
}

const dockerDesktop = findDockerDesktop();
if (dockerDesktop) {
  try {
    console.log('Starting Docker Desktop; waiting for its engine to become ready…');
    await startDockerDesktop(dockerDesktop);
  } catch (error) {
    console.error(`Could not start Docker Desktop: ${error.message}`);
    process.exit(1);
  }
} else if (process.platform === 'win32') {
  console.error('Docker Desktop was not found. Install and start Docker Desktop, then run npm run dev again.');
  process.exit(1);
} else {
  console.error('Docker is installed but its daemon is not running. Start the Docker service, then run npm run dev again.');
  process.exit(1);
}

const deadline = Date.now() + startupTimeoutMs;
while (Date.now() < deadline) {
  if (await dockerIsReady()) {
    console.log('Docker engine is ready.');
    process.exit(0);
  }
  await new Promise((resolve) => setTimeout(resolve, pollIntervalMs));
}

console.error('Docker Desktop did not become ready within 3 minutes. Check Docker Desktop, then retry npm run dev.');
process.exit(1);
