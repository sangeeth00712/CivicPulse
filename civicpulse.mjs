import { spawn, spawnSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { setTimeout as pause } from 'node:timers/promises'
import { createServer } from 'node:net'

process.chdir(fileURLToPath(new URL('.', import.meta.url)))
const mode = process.argv[2] ?? 'run'
const jar = 'target/civicpulse-backend-0.1.0-SNAPSHOT.jar'
const origin = 'http://localhost:5173'
const children = new Set()
let stopping = false

function stop(code) {
  if (stopping) return
  stopping = true
  process.exitCode = code
  for (const child of children) child.kill('SIGTERM')
}

function launch(command, args, cwd, env) {
  const child = spawn(command, args, { cwd, env, stdio: 'inherit' })
  children.add(child)
  child.on('error', error => { console.error(error.message); stop(1) })
  child.on('exit', code => {
    children.delete(child)
    if (!stopping) {
      console.error(cwd, 'stopped unexpectedly', code)
      stop(1)
    }
  })
}

function build(command, args, cwd) {
  const result = spawnSync(command, args, {
    cwd, stdio: 'inherit', env: { ...process.env, VITE_API_BASE_URL: '' }
  })
  if (result.error) throw result.error
  if (result.status !== 0) throw Error(command + ' failed in ' + cwd)
}

function free(port, host) {
  return new Promise((resolve, reject) => {
    const server = createServer()
    server.once('error', reject)
    server.listen(port, host, () => server.close(resolve))
  })
}

async function check() {
  for (const [path, status, valid] of [
    ['/login', 200, text => /id=["']root["']/.test(text)],
    ['/actuator/health', 200, text => JSON.parse(text).status === 'UP'],
    ['/api/auth/csrf', 200, text => Boolean(JSON.parse(text).token)],
    ['/api/admin/analytics', 401, () => true]
  ]) {
    const response = await fetch(origin + path, { redirect: 'manual', signal: AbortSignal.timeout(3000) })
    const body = await response.text()
    if (response.status !== status || !valid(body)) {
      throw Error(path + ' returned HTTP ' + response.status + ', expected ' + status + ' with a valid response')
    }
  }
  console.log('Passed login page, health, CSRF and anonymous admin access checks.')
}

async function run() {
  if (mode === 'check') return check()
  if (!['run', 'start'].includes(mode)) throw Error('Usage: node civicpulse.mjs [run|start|check]')
  if (!process.loadEnvFile) throw Error('Use Node 22 or newer.')
  if (!existsSync('.env')) throw Error('Missing project root .env. Restore your local configuration.')
  await free(5173, 'localhost')
  await free(8080, '127.0.0.1')
  if (mode === 'run') {
    build('mvn', ['clean', 'package', '-Dspring.profiles.active=test'], 'backend')
    build('npm', ['test'], 'frontend')
    build('npm', ['run', 'build'], 'frontend')
  }
  if (!existsSync('backend/' + jar) || !existsSync('frontend/dist/index.html')) {
    throw Error('Missing build output. Run node civicpulse.mjs first.')
  }
  const frontendEnv = { ...process.env }
  process.loadEnvFile('.env')
  if (process.env.SPRING_PROFILES_ACTIVE?.split(',').some(p => p.trim() === 'test')) {
    throw Error('Remove the test profile from the runtime environment.')
  }
  for (const signal of ['SIGINT', 'SIGTERM']) process.on(signal, () => stop(0))
  launch('java', ['-jar', jar, '--server.address=127.0.0.1', '--server.port=8080',
    '--CIVICPULSE_SLA_DEMO=false'], 'backend', process.env)
  launch(process.execPath, ['node_modules/vite/bin/vite.js', 'preview', '--config',
    'vite.demo.config.mjs'], 'frontend', frontendEnv)
  const deadline = Date.now() + 90000
  while (!stopping) {
    await pause(1000)
    if (stopping) return
    try {
      await check()
      if (!stopping) console.log('Open ' + origin + '/login — Ctrl+C stops both services.')
      return
    } catch (error) {
      if (Date.now() >= deadline) throw error
    }
  }
}
run().catch(error => { console.error(error.message, error.cause?.code ?? ''); stop(1) })
