import { randomBytes } from 'node:crypto';
import { writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const root = path.dirname(fileURLToPath(import.meta.url));
const envPath = path.join(root, '..', '.env');
const envContents = [
  `JWT_SECRET=${randomBytes(48).toString('base64url')}`,
  'JWT_EXPIRY_MINUTES=60',
  'MYSQL_DATABASE=foodbridge',
  'MYSQL_USER=foodbridge',
  'MYSQL_PASSWORD=foodbridge',
  'DB_PASSWORD=foodbridge',
  'MYSQL_ROOT_PASSWORD=root',
  'MYSQL_PORT=3307',
  '',
].join('\n');

try {
  await writeFile(envPath, envContents, { encoding: 'utf8', mode: 0o600, flag: 'wx' });
  console.log('Created a gitignored .env with a fresh local JWT secret and development database settings.');
} catch (error) {
  if (error.code === 'EEXIST') {
    console.log('Using the existing root .env configuration.');
  } else {
    console.error(`Could not prepare the local .env file: ${error.message}`);
    process.exitCode = 1;
  }
}
