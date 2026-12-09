import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'

// 在独立验收库运行。保留带验收标记的记录，供管理员从界面核对。
const base = process.env.API_BASE || 'http://127.0.0.1:8080'
const peer = process.env.PEER_BASE || 'http://127.0.0.1:8081'
const label = randomBytes(5).toString('hex')
assert.notEqual(base, peer, '请提供两个不同实例的直连地址')
const password = () => randomBytes(18).toString('hex')
const adminPassword = process.env.ADMIN_PASSWORD
assert.ok(adminPassword, '需要通过环境变量提供当前管理员密码')

async function call(host, path, { method = 'GET', body, token, status = 200 } = {}) {
  const headers = {}
  if (token) headers.Authorization = 'Bearer ' + token
  if (body) headers['Content-Type'] = 'application/json'
  const response = await fetch(host + '/api' + path, {
    method,
    headers,
    body: body && JSON.stringify(body),
    signal: AbortSignal.timeout(45000),
  })
  const result = await response.json()
  assert.equal(response.status, status, method + ' ' + path + ' ' + result.message)
  if (status === 200) assert.equal(result.code, 0, result.message)
  return result.data
}

const login = (host, username, pass, status) =>
  call(host, '/auth/login', {
    method: 'POST',
    body: { username, password: pass },
    status,
  })
const { token: admin } = await login(base, process.env.ADMIN_USERNAME || 'admin', adminPassword)
const rootCall = (path, options) => call(base, path, { token: admin, ...options })
const roles = await rootCall('/system/roles')
assert.ok(roles.find((r) => r.code === 'EDITOR'))
const permissions = ['dashboard:read', 'archive:read', 'archive:write']
const roleName = '验收角色 ' + label
const roleId = await rootCall('/system/roles', {
  method: 'POST',
  body: { code: 'QA_' + label.toUpperCase(), name: roleName, permissions },
})
const username = 'qa_' + label
let pass = password()
const user = { username, password: pass, displayName: '验收录入员 ' + label, enabled: true, roleId }
const uid = await rootCall('/system/users', { method: 'POST', body: user })
const { token } = await login(base, username, pass)
const peerCall = (path, options) => call(peer, path, { token, ...options })
assert.equal((await peerCall('/auth/me')).id, uid)
console.log('通过：A 登录，B 读取同一会话')

await peerCall('/system/users', { status: 403 })
await peerCall('/system/users/' + uid, {
  method: 'PUT',
  body: {
    displayName: user.displayName,
    enabled: true,
    roleId: roles.find((r) => r.code === 'ADMIN').id,
  },
  status: 403,
})
const categories = await rootCall('/categories')
const record = {
  code: 'QA-' + label,
  name: '验收院落 ' + label,
  district: '演示区',
  location: '验证点位',
  categoryId: categories[0].id,
  level: '未定级',
  ownerUnit: '演示单位',
  ownership: '集体',
  ownershipStatus: '权属清晰',
  description: '自动化验证生成',
  area: 18.25,
}
const archive = await rootCall('/archives', { method: 'POST', body: record })
const path = '/archives/' + archive.id
const edit = { ...record, version: archive.version, description: '已核对验收记录' }
await peerCall(path, { method: 'PUT', body: edit, status: 403 })
await rootCall(path, { method: 'PUT', body: edit })
assert.equal((await peerCall(path)).description, edit.description)
await rootCall(path, { method: 'PUT', body: edit, status: 409 })
assert.ok(
  (await peerCall('/archives?keyword=' + record.code)).list.some((a) => a.id === archive.id),
)
console.log('通过：档案检索、编辑、并发版本、越权修改与自行提权拒绝')

await rootCall('/system/roles/' + roleId, {
  method: 'PUT',
  body: { name: roleName, permissions: ['dashboard:read'] },
})
await peerCall('/archives', { status: 403 })
assert.deepEqual((await peerCall('/auth/me')).permissions, ['dashboard:read'])
console.log('通过：A 撤销角色权限，B 上已有会话立即受限')

const userPath = '/system/users/' + uid
const setEnabled = (enabled) =>
  rootCall(userPath, { method: 'PUT', body: { displayName: user.displayName, roleId, enabled } })
await setEnabled(false)
await peerCall('/auth/me', { status: 401 })
await login(peer, username, pass, 401)
await setEnabled(true)
await peerCall('/auth/me', { status: 401 })
let session = await login(peer, username, pass)
let nextPassword = password()
await call(base, '/auth/password', {
  method: 'PUT',
  token: session.token,
  body: { oldPassword: pass, newPassword: nextPassword },
})
await call(peer, '/auth/me', { token: session.token, status: 401 })
await login(peer, username, pass, 401)
pass = nextPassword
session = await login(base, username, pass)
nextPassword = password()
await rootCall(userPath + '/password', { method: 'PUT', body: { newPassword: nextPassword } })
await call(peer, '/auth/me', { token: session.token, status: 401 })
session = await login(peer, username, nextPassword)
await call(base, '/auth/logout', { method: 'POST', token: session.token })
await call(peer, '/auth/me', { token: session.token, status: 401 })
await setEnabled(false)
console.log('通过：停用、重新启用、改密、管理员重置及跨实例退出')

const audit = await rootCall('/system/audits?size=100&keyword=' + username)
assert.ok(
  audit.list.some((row) => row.username === username && row.action.includes('拒绝')),
  '应记录权限拒绝',
)
await rootCall('/auth/logout', { method: 'POST' })
console.log('通过：审计日志。验收批次 ' + label)
