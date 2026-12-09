import { spawnSync } from 'node:child_process'
import { readFileSync } from 'node:fs'
// 演示数据与业务迁移分别运行。采用同一连接导入演示批次、二进制模型与完成标记。
const model = readFileSync(
  new URL('../yudao-ui/yudao-ui-admin-vue3/public/models/courtyard.glb', import.meta.url),
)
const sql =
  "SET @courtyard_glb=FROM_BASE64('" +
  model.toString('base64') +
  "');\n" +
  readFileSync(new URL('../sql/mysql/demo.sql', import.meta.url), 'utf8')
const useLocal = Boolean(process.env.MYSQL_CLIENT)
const args = useLocal
  ? [
      '--no-defaults',
      '--default-character-set=utf8mb4',
      '--host=' + process.env.MYSQL_HOST,
      '--port=' + process.env.MYSQL_PORT,
      '--user=' + process.env.DB_USER,
      process.env.MYSQL_DATABASE,
    ]
  : [
      'compose',
      'exec',
      '-T',
      'mysql',
      'sh',
      '-ec',
      'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --default-character-set=utf8mb4 -u"$MYSQL_USER" "$MYSQL_DATABASE"',
    ]
const res = spawnSync(useLocal ? process.env.MYSQL_CLIENT : 'docker', args, {
  input: sql,
  env: { ...process.env, MYSQL_PWD: process.env.DB_PASSWORD },
  stdio: ['pipe', 'inherit', 'inherit'],
})
if (res.error) throw res.error
process.exitCode = res.status ?? 1
