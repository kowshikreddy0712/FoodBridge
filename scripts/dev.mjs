import { spawn, spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, readdirSync } from 'node:fs'
import net from 'node:net'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const frontend = path.join(root, 'frontend')
const children = new Set()
const env = { ...process.env }
const windowsSystem = env.SystemRoot || 'C:\\Windows'
const commandShell = env.ComSpec && existsSync(env.ComSpec)
  ? env.ComSpec
  : path.join(windowsSystem, 'System32', 'cmd.exe')
const processTerminator = path.join(windowsSystem, 'System32', 'taskkill.exe')

env.MYSQL_HOST ||= '127.0.0.1'
env.MYSQL_DATABASE ||= 'foodbridge'
env.MYSQL_USER ||= 'foodbridge'
env.MYSQL_PASSWORD ||= 'foodbridge'
env.MYSQL_ROOT_PASSWORD ||= 'root'
env.MYSQL_PORT ||= '13306'
env.JWT_SECRET ||= 'foodbridge-local-dev-jwt-secret-key-32bytes'
env.SPRING_PROFILES_ACTIVE ||= 'dev'

function javaVersion(javaPath) {
  const result = spawnSync(javaPath, ['-version'], { encoding: 'utf8', windowsHide: true })
  const output = `${result.stdout || ''}\n${result.stderr || ''}`
  const match = output.match(/version "(\d+)/)
  return match ? Number(match[1]) : null
}

function findJava25() {
  const candidates = []
  if (env.JAVA_HOME) candidates.push(path.join(env.JAVA_HOME, 'bin', 'java.exe'))
  if (process.platform === 'win32') {
    for (const base of [
      path.join(env.ProgramFiles || 'C:\\Program Files', 'Eclipse Adoptium'),
      path.join(env.ProgramFiles || 'C:\\Program Files', 'Microsoft'),
      path.join(env.ProgramFiles || 'C:\\Program Files', 'Java'),
    ]) {
      if (!existsSync(base)) continue
      for (const entry of readdirSync(base, { withFileTypes: true })) {
        if (entry.isDirectory() && /^jdk/i.test(entry.name)) {
          candidates.push(path.join(base, entry.name, 'bin', 'java.exe'))
        }
      }
    }
  }

  const seen = new Set()
  for (const candidate of candidates) {
    if (seen.has(candidate) || !existsSync(candidate)) continue
    seen.add(candidate)
    if (javaVersion(candidate) === 25) return path.dirname(path.dirname(candidate))
  }

  const pathJava = process.platform === 'win32' ? 'java.exe' : 'java'
  if (javaVersion(pathJava) === 25) return null
  throw new Error('Java 25 is required. Install JDK 25 or set JAVA_HOME to its installation folder.')
}

function prependPath(directory) {
  const key = Object.keys(env).find((name) => name.toLowerCase() === 'path') || 'PATH'
  env[key] = `${directory}${path.delimiter}${env[key] || ''}`
}

function runOnce(command, args, options = {}) {
  return new Promise((resolve) => {
    const child = spawn(command, args, {
      cwd: root,
      env,
      stdio: 'inherit',
      windowsHide: true,
      ...options,
    })
    child.once('error', () => resolve(1))
    child.once('exit', (code) => resolve(code ?? 1))
  })
}

function canConnect(host, port) {
  return new Promise((resolve) => {
    const socket = net.createConnection({ host, port: Number(port) })
    socket.setTimeout(1000)
    socket.once('connect', () => {
      socket.destroy()
      resolve(true)
    })
    socket.once('error', () => resolve(false))
    socket.once('timeout', () => {
      socket.destroy()
      resolve(false)
    })
  })
}

async function isFoodBridgeBackendRunning() {
  try {
    const response = await fetch('http://127.0.0.1:8080/actuator/health', {
      signal: AbortSignal.timeout(2000),
    })
    if (!response.ok) return false
    const health = await response.json()
    return health.status === 'UP'
  } catch {
    return false
  }
}

async function isFoodBridgeFrontendRunning() {
  try {
    const response = await fetch('http://localhost:5173/', {
      signal: AbortSignal.timeout(2000),
    })
    if (!response.ok) return false
    return /<title>FoodBridge\b/i.test(await response.text())
  } catch {
    return false
  }
}

async function selectDatabase() {
  if (env.SKIP_DB_CONTAINER === 'true') {
    if (!(await canConnect(env.MYSQL_HOST, env.MYSQL_PORT))) {
      throw new Error(`No MySQL server is reachable at ${env.MYSQL_HOST}:${env.MYSQL_PORT}.`)
    }
    console.log(`Using existing MySQL at ${env.MYSQL_HOST}:${env.MYSQL_PORT}.`)
    return
  }

  const composeExit = await runOnce('docker', ['compose', 'up', '-d', '--wait', 'mysql'])
  if (composeExit === 0 && await canConnect(env.MYSQL_HOST, env.MYSQL_PORT)) {
    console.log(`MySQL is ready at ${env.MYSQL_HOST}:${env.MYSQL_PORT}.`)
    return
  }

  if (await canConnect(env.MYSQL_HOST, env.MYSQL_PORT)) {
    console.log(`Docker unavailable; using MySQL at ${env.MYSQL_HOST}:${env.MYSQL_PORT}.`)
    return
  }

  await startLocalMySql()
}

function findMySqlBinaries() {
  const bases = [
    env.MYSQL_HOME,
    path.join(env.ProgramFiles || 'C:\\Program Files', 'MySQL', 'MySQL Server 8.0', 'bin'),
    path.join(env.ProgramFiles || 'C:\\Program Files', 'MySQL', 'MySQL Server 8.4', 'bin'),
  ].filter(Boolean)

  for (const base of bases) {
    const server = path.join(base, process.platform === 'win32' ? 'mysqld.exe' : 'mysqld')
    const client = path.join(base, process.platform === 'win32' ? 'mysql.exe' : 'mysql')
    if (existsSync(server) && existsSync(client)) return { server, client, base }
  }
  throw new Error('Docker is unavailable and MySQL Server binaries were not found. Start Docker Desktop or install MySQL Server.')
}

function sqlString(value) {
  return `'${value.replaceAll('\\', '\\\\').replaceAll("'", "''")}'`
}

async function startLocalMySql() {
  const { server, client, base } = findMySqlBinaries()
  const dataRoot =
    env.FOODBRIDGE_MYSQL_DATA_DIR ||
    (process.platform === 'win32'
      ? path.join(env.LOCALAPPDATA || env.USERPROFILE, 'FoodBridge', 'mysql-data')
      : path.join(env.HOME, '.local', 'share', 'foodbridge', 'mysql-data'))
  const database = env.MYSQL_DATABASE.replaceAll('`', '``')
  const isInitialized = existsSync(path.join(dataRoot, 'auto.cnf'))

  mkdirSync(dataRoot, { recursive: true })
  if (!isInitialized) {
    console.log(`Initializing a private MySQL data directory at ${dataRoot}...`)
    const initialized = await runOnce(server, [
      '--initialize-insecure',
      `--basedir=${base}`,
      `--datadir=${dataRoot}`,
    ])
    if (initialized !== 0) throw new Error('Could not initialize the private MySQL data directory.')
  }

  env.MYSQL_HOST = '127.0.0.1'
  const mysqlLog = path.join(dataRoot, 'mysqld.log')
  const mysqlServer = spawn(server, [
    `--basedir=${base}`,
    `--datadir=${dataRoot}`,
    `--port=${env.MYSQL_PORT}`,
    '--bind-address=127.0.0.1',
    '--mysqlx=OFF',
    `--log-error=${mysqlLog}`,
  ], {
    cwd: root,
    env,
    stdio: 'ignore',
    windowsHide: true,
    detached: process.platform === 'win32',
  })
  mysqlServer.unref()
  mysqlServer.once('error', (error) => {
    console.error(`MySQL failed to start: ${error.message}`)
  })
  let ready = false
  for (let attempt = 0; attempt < 60; attempt += 1) {
    if (await canConnect(env.MYSQL_HOST, env.MYSQL_PORT)) {
      ready = true
      break
    }
    await new Promise((resolve) => setTimeout(resolve, 1000))
  }
  if (!ready) throw new Error(`Private MySQL did not become ready on port ${env.MYSQL_PORT}.`)

  const rootPassword = sqlString(env.MYSQL_ROOT_PASSWORD)
  const appPassword = sqlString(env.MYSQL_PASSWORD)
  if (!isInitialized) {
    const setRootPassword = await runOnce(client, [
      '--protocol=TCP',
      '--host=127.0.0.1',
      `--port=${env.MYSQL_PORT}`,
      '--user=root',
      '--skip-password',
      `--execute=ALTER USER 'root'@'localhost' IDENTIFIED BY ${rootPassword}`,
    ])
    if (setRootPassword !== 0) throw new Error('Could not secure the private MySQL root account.')
  }

  const provisioned = await runOnce(client, [
    '--protocol=TCP',
    '--host=127.0.0.1',
    `--port=${env.MYSQL_PORT}`,
    '--user=root',
    `--password=${env.MYSQL_ROOT_PASSWORD}`,
    `--execute=CREATE DATABASE IF NOT EXISTS \`${database}\`; CREATE USER IF NOT EXISTS 'foodbridge'@'%' IDENTIFIED BY ${appPassword}; ALTER USER 'foodbridge'@'%' IDENTIFIED BY ${appPassword}; GRANT ALL PRIVILEGES ON \`${database}\`.* TO 'foodbridge'@'%';`,
  ])
  if (provisioned !== 0) throw new Error('Could not provision the FoodBridge database and application user.')

  console.log(`Private MySQL is ready at ${env.MYSQL_HOST}:${env.MYSQL_PORT}.`)
}

function start(label, command, args, options = {}) {
  console.log(`Starting ${label}...`)
  const child = spawn(command, args, {
    cwd: root,
    env,
    stdio: 'inherit',
    windowsHide: true,
    ...options,
  })
  children.add(child)
  child.once('error', (error) => {
    console.error(`${label} failed to start: ${error.message}`)
    shutdown(1)
  })
  child.once('exit', (code) => {
    children.delete(child)
    if (!stopping) {
      console.error(`${label} stopped${code ? ` with exit code ${code}` : ''}.`)
      shutdown(code || 1)
    }
  })
}

let stopping = false
function shutdown(exitCode = 0) {
  if (stopping) return
  stopping = true
  for (const child of children) {
    if (process.platform === 'win32' && child.pid) {
      const killer = spawn(processTerminator, ['/PID', String(child.pid), '/T', '/F'], {
        stdio: 'ignore',
        windowsHide: true,
      })
      killer.unref()
    } else {
      child.kill('SIGTERM')
    }
  }
  setTimeout(() => process.exit(exitCode), 500)
}

process.on('SIGINT', () => shutdown(0))
process.on('SIGTERM', () => shutdown(0))

try {
  const javaHome = findJava25()
  if (javaHome) {
    env.JAVA_HOME = javaHome
    prependPath(path.join(javaHome, 'bin'))
  }

  if (!existsSync(path.join(frontend, 'node_modules'))) {
    throw new Error('Frontend dependencies are missing. Run "npm install --prefix frontend" first.')
  }

  const backendRunning = await isFoodBridgeBackendRunning()
  const frontendRunning = await isFoodBridgeFrontendRunning()

  if (!backendRunning && await canConnect('127.0.0.1', 8080)) {
    throw new Error('Port 8080 is occupied by a service that is not a healthy FoodBridge backend.')
  }
  if (!frontendRunning && await canConnect('localhost', 5173)) {
    throw new Error('Port 5173 is occupied by a service that is not the FoodBridge frontend.')
  }

  if (!backendRunning) {
    await selectDatabase()
    if (process.platform === 'win32') {
      start('Backend', commandShell, ['/d', '/s', '/c', 'mvnw.cmd spring-boot:run'])
    } else {
      start('Backend', './mvnw', ['spring-boot:run'])
    }
  } else {
    console.log('Reusing the running FoodBridge backend.')
  }

  if (!frontendRunning) {
    const npmCli = env.npm_execpath
    if (!npmCli) throw new Error('Could not locate npm. Run this command from an npm installation.')
    start('Frontend', process.execPath, [npmCli, 'run', 'dev:frontend'], { cwd: frontend })
  } else {
    console.log('Reusing the running FoodBridge frontend.')
  }

  console.log('\nFoodBridge development stack:')
  console.log('  Frontend: http://localhost:5173')
  console.log('  Backend:  http://localhost:8080')
  console.log(`  MySQL:    ${env.MYSQL_HOST}:${env.MYSQL_PORT}`)
  console.log('Press Ctrl+C to stop the application services.')
} catch (error) {
  console.error(`\nFoodBridge startup failed: ${error.message}`)
  shutdown(1)
}
