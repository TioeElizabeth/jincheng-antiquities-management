import { spawn } from 'node:child_process'
import { fileURLToPath } from 'node:url'
import { existsSync } from 'node:fs'

const jar = fileURLToPath(new URL('../backend/target/antiquities-1.0.0.jar', import.meta.url))
if (!existsSync(jar)) throw new Error('请先构建 backend/pom.xml')
const port = Number(process.argv[2] || process.env.SERVER_PORT || 8080)
if (!Number.isInteger(port) || port < 1 || port > 65535) throw new Error('端口无效')
const child = spawn('java', ['-jar', jar, '--server.address=127.0.0.1'], {
  env: { ...process.env, SERVER_PORT: String(port) },
  stdio: 'inherit',
})
child.on('error', (error) => {
  console.error(error.message)
  process.exitCode = 1
})
child.on('exit', (code) => {
  process.exitCode = code ?? 1
})
for (const signal of ['SIGINT', 'SIGTERM']) process.once(signal, () => child.kill(signal))
