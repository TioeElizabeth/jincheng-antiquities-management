import { randomBytes } from 'node:crypto'
import { writeFile } from 'node:fs/promises'

// 仅在新工作区初始化；已有环境可能对应持久化数据库，不能覆盖。
const secret = () => randomBytes(24).toString('hex')
const config = [
  'DB_USER=heritage',
  `DB_PASSWORD=${secret()}`,
  `MYSQL_ROOT_PASSWORD=${secret()}`,
  `REDIS_PASSWORD=${secret()}`,
  'ADMIN_USERNAME=admin',
  `ADMIN_PASSWORD=${secret()}`,
  'WEB_PORT=8090',
  'API_PORT=8080',
  'PEER_PORT=8081',
]
await writeFile(new URL('../.env', import.meta.url), config.join('\n') + '\n', {
  flag: 'wx',
  mode: 0o600,
})
console.log('已生成 .env。首次登录账号和口令保存在该文件内。')
