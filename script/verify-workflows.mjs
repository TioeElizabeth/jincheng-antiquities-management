import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'

// 在独立演示库执行。验收档案留在台账中供核对，临时账号结束后停用。
const base = (process.env.API_BASE || 'http://127.0.0.1:8080') + '/api'
const label = randomBytes(5).toString('hex')
const name = (text) => '验收 ' + label + ' ' + text
assert.ok(process.env.ADMIN_PASSWORD, '请在环境变量中提供测试库管理员密码')

async function api(token, path, { method = 'GET', body, status = 200, binary = false } = {}) {
  const headers = {}
  if (token) headers.Authorization = 'Bearer ' + token
  const multipart = body instanceof FormData
  if (body && !multipart) headers['Content-Type'] = 'application/json'
  const res = await fetch(base + path, {
    method,
    headers,
    body: multipart ? body : JSON.stringify(body),
    signal: AbortSignal.timeout(20000),
  })
  if (binary && res.status === 200) return res.text()
  const json = await res.json()
  assert.equal(res.status, status, method + ' ' + path + ' ' + json.message)
  if (status === 200) assert.equal(json.code, 0)
  return json.data
}

const login = async (username, password) =>
  (await api(null, '/auth/login', { method: 'POST', body: { username, password } })).token
const admin = await login(process.env.ADMIN_USERNAME || 'admin', process.env.ADMIN_PASSWORD)
const admins = await api(admin, '/system/roles')
const accounts = []
async function account(role, tag) {
  const username = 'wf_' + tag + '_' + label
  const password = randomBytes(18).toString('hex')
  const fields = {
    roleId: admins.find((r) => r.code === role).id,
    displayName: name(tag),
    enabled: true,
  }
  const id = await api(admin, '/system/users', {
    method: 'POST',
    body: { ...fields, username, password },
  })
  accounts.push({ id, ...fields })
  return login(username, password)
}

const post = (token, path, body, status = 200) => api(token, path, { method: 'POST', body, status })
const act = (token, id, action, status = 200) =>
  post(token, '/cases/' + id + '/actions', { action, note: name('流程记录 ' + action) }, status)
async function attach(token, content) {
  const data = new FormData()
  data.set('file', new Blob([content], { type: 'text/plain' }), 'sample.txt')
  return (await post(token, '/files', data)).id
}

try {
  const writer = await account('MANAGER', 'author')
  const checker = await account('MANAGER', 'reviewer')
  const viewer = await account('VIEWER', 'viewer')
  const station = await account('STATION_CHIEF', 'station')
  const city = await account('CITY_CHIEF', 'city')
  const county = await account('COUNTY_CHIEF', 'county')
  const inspector = await account('GUARDIAN', 'guardian')
  const category = await post(admin, '/categories', {
    name: name('类别'),
    description: '验收用分类',
  })
  const directory = await post(admin, '/directories', { name: name('总目录') })
  const subdir = await post(admin, '/directories', { name: name('子目录'), parentId: directory.id })
  await api(admin, '/directories/' + directory.id, {
    method: 'PUT',
    body: { name: directory.name, parentId: subdir.id },
    status: 400,
  })
  await post(viewer, '/categories', { name: name('禁止的分类') }, 403)
  const archive = await post(writer, '/archives', {
    code: 'WF-' + label,
    name: name('院落'),
    categoryId: category.id,
    district: '演示区',
    location: '演示街',
    level: '未定级',
    ownerUnit: '演示甲单位',
    ownership: '集体',
    ownershipStatus: '待核实',
  })

  const property = await post(writer, '/cases', {
    kind: 'PROPERTY',
    title: name('权属复核'),
    description: '依据虚构归档材料调整',
    category: '划转',
    archiveId: archive.id,
    newOwner: '演示乙单位',
    fileId: await attach(writer, '演示产权材料'),
  })
  await act(writer, property.id, 'APPROVE', 403)
  await act(city, property.id, 'APPROVE', 403)
  assert.equal((await act(station, property.id, 'APPROVE')).status, '待复核')
  await act(city, property.id, 'APPROVE', 403)
  await act(station, property.id, 'APPROVE', 403)
  assert.equal((await act(county, property.id, 'APPROVE')).status, '已生效')
  assert.equal((await api(admin, '/archives/' + archive.id)).ownerUnit, '演示乙单位')
  console.log('通过：分类与目录约束、产权两级复核、禁止自审与同人复核、台账权属同步')

  const high = await post(writer, '/archives', {
    code: 'CITY-' + label,
    name: name('省保示例'),
    categoryId: category.id,
    district: '演示区',
    location: '验收点位',
    level: '省保',
    ownerUnit: '演示单位',
    ownership: '集体',
    ownershipStatus: '权属清晰',
    longitude: 112.45,
    latitude: 35.52,
  })
  const mapped = await api(writer, '/properties/points')
  assert.equal(mapped.find((p) => p.id === high.id).longitude, 112.45)
  await api(inspector, '/system/users', { status: 403 })
  const graded = await post(inspector, '/cases', {
    kind: 'HAZARD',
    title: name('分级审核'),
    description: '巡查演练',
    category: '环境风险',
    severity: '三级',
    archiveId: high.id,
  })
  await act(county, graded.id, 'APPROVE', 403)
  await act(station, graded.id, 'APPROVE')
  await act(county, graded.id, 'APPROVE', 403)
  assert.equal((await act(city, graded.id, 'APPROVE')).status, '待整改填报')
  console.log('通过：文保员上报、文化站初审、市县按保护级别复核及坐标查询')
  const hazard = await post(writer, '/cases', {
    kind: 'HAZARD',
    title: name('排水隐患'),
    description: '模拟巡查发现积水',
    category: '环境风险',
    severity: '三级',
    archiveId: archive.id,
  })
  assert.equal((await act(admin, hazard.id, 'REJECT')).status, '已退回')
  await act(checker, hazard.id, 'RESUBMIT', 403)
  await act(writer, hazard.id, 'RESUBMIT')
  await act(checker, hazard.id, 'APPROVE')
  assert.equal((await act(admin, hazard.id, 'APPROVE')).status, '待整改填报')
  await act(checker, hazard.id, 'RECTIFY', 403)
  const evidence = name('整改完成后的复查材料')
  await post(writer, '/cases/' + hazard.id + '/actions', {
    action: 'RECTIFY',
    note: '清理排水口并复查',
    result: '排水恢复',
    fileId: await attach(writer, evidence),
  })
  await act(admin, hazard.id, 'APPROVE')
  assert.equal((await act(checker, hazard.id, 'APPROVE')).status, '已闭环')
  const history = (await api(writer, '/cases/' + hazard.id)).history
  assert.ok(history.length >= 8)
  const event = history.find((row) => row.resultText === '排水恢复')
  const evidencePath = '/cases/' + hazard.id + '/history/' + event.id + '/attachment'
  assert.equal(await api(checker, evidencePath, { binary: true }), evidence)
  await api(viewer, evidencePath, { status: 403 })
  assert.ok(
    (await api(writer, '/exports/hazards?keyword=' + label, { binary: true })).includes(
      hazard.title,
    ),
  )
  assert.ok(
    (await api(writer, '/exports/archives?keyword=' + label, { binary: true })).includes(
      archive.code,
    ),
  )
  const notifications = await api(writer, '/messages')
  const message = notifications.list.find((item) => item.title.includes(label))
  assert.ok(message)
  await post(viewer, '/messages/' + message.id + '/read', undefined, 404)
  await post(writer, '/messages/' + message.id + '/read')
  assert.ok((await api(writer, '/messages')).list.find((item) => item.id === message.id).isRead)
  console.log('通过：隐患退回、重新提交、两级立项、整改、两级验收、收件人隔离')

  const original = name('公开演示文本，仅供核验下载内容')
  const fileId = await attach(writer, original)
  const item = {
    kind: 'RESOURCE',
    title: name('采集资料'),
    description: '验收资源',
    directoryId: subdir.id,
    fileId,
  }
  await post(checker, '/cases', item, 403)
  const resource = await post(writer, '/cases', item)
  await api(viewer, '/cases/' + resource.id, { status: 403 })
  assert.equal(
    (await api(viewer, '/directories')).find((row) => row.id === subdir.id).pendingCount,
    0,
  )
  assert.equal(
    (await api(writer, '/directories')).find((row) => row.id === subdir.id).pendingCount,
    1,
  )
  await act(checker, resource.id, 'APPROVE')
  const catalog = (await api(viewer, '/directories')).find((row) => row.id === subdir.id)
  assert.equal(catalog.resourceCount, 1)
  assert.equal(catalog.publishedCount, 1)
  assert.equal(catalog.pendingCount, 0)
  const request = {
    kind: 'DOWNLOAD',
    title: name('使用申请'),
    description: '验证文件内容一致性',
    resourceId: resource.id,
  }
  await post(viewer, '/cases', request, 403)
  await api(viewer, '/cases/' + resource.id + '/attachment', { status: 403 })
  const grant = await post(writer, '/cases', request)
  await act(writer, grant.id, 'APPROVE', 403)
  const download = '/cases/' + grant.id + '/download'
  await api(writer, download, { status: 403 })
  await act(checker, grant.id, 'APPROVE')
  await api(checker, download, { status: 403 })
  assert.equal(await api(writer, download, { binary: true }), original)
  assert.equal((await api(writer, '/cases/' + resource.id)).downloads.length, 1)
  assert.equal((await api(viewer, '/cases/' + resource.id)).downloads.length, 0)
  const grants = await api(
    writer,
    '/cases?kind=DOWNLOAD&mine=true&status=' + encodeURIComponent('待审核,已通过'),
  )
  assert.ok(grants.list.some((item) => item.id === grant.id))
  const adminGrant = await post(admin, '/cases', { ...request, title: name('管理员本人下载') })
  const adminDetail = await api(admin, '/cases/' + adminGrant.id)
  assert.deepEqual(adminDetail.availableActions, ['APPROVE', 'REJECT'])
  const queue = await api(
    admin,
    '/cases?kind=DOWNLOAD&keyword=' + encodeURIComponent(adminGrant.title),
  )
  assert.ok(queue.list.find((row) => row.id === adminGrant.id).availableActions.includes('APPROVE'))
  assert.equal((await act(admin, adminGrant.id, 'APPROVE')).status, '已通过')
  assert.equal(
    await api(admin, '/cases/' + adminGrant.id + '/download', { binary: true }),
    original,
  )
  const audits = await api(
    admin,
    '/system/audits?keyword=' + encodeURIComponent('DOWNLOAD #' + adminGrant.id),
  )
  assert.ok(audits.list.some((row) => row.action === '系统管理员自审下载申请 · 已通过'))
  console.log('通过：文件挂接、普通账号自审拒绝、系统管理员自审下载、审计与下载内容校对')

  const guardian = await post(admin, '/guardians', {
    name: name('巡查员'),
    district: '演示区',
    unit: '文化站',
    site: '演示院落',
  })
  await api(admin, '/guardians/' + guardian.id, {
    method: 'PUT',
    body: { name: guardian.name, district: '演示区', unit: '文化站', site: '演示院落乙' },
  })
  const roster = await api(viewer, '/guardians?keyword=' + label)
  assert.equal(roster.list.find((row) => row.id === guardian.id)?.site, '演示院落乙')
  assert.ok(
    (await api(viewer, '/organization')).some((row) => row.unit === '文化站' && row.members > 0),
  )
  assert.ok(
    (await api(viewer, '/exports/guardians?keyword=' + label, { binary: true })).includes(
      guardian.name,
    ),
  )
  await api(viewer, '/guardians/' + guardian.id, { method: 'DELETE', status: 403 })
  await api(admin, '/guardians/' + guardian.id, { method: 'DELETE' })
  assert.equal((await api(viewer, '/guardians?keyword=' + label)).total, 0)
  const stats = await api(admin, '/dashboard')
  assert.ok(stats.archiveCount > 0 && stats.resourceCount > 0 && stats.recent.length > 0)
  console.log('通过：文保员增改查删、组织权限与工作台实时统计。业务验收批次 ' + label)
} finally {
  for (const { id, displayName, roleId } of accounts) {
    await api(admin, '/system/users/' + id, {
      method: 'PUT',
      body: { displayName, roleId, enabled: false },
    })
  }
  await post(admin, '/auth/logout')
}
