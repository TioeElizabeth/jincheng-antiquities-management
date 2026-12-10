import assert from 'node:assert/strict'
import { chromium } from 'playwright'
import { verifyPermissions } from './permissions.mjs'
import { verifyHazardReview } from './hazard-review.mjs'
import { mkdir } from 'node:fs/promises'
import { join } from 'node:path'

// 通过真实浏览器验证登录、路由、表格检索、版本化编辑、详情和退出。
const origin = process.env.WEB_BASE || 'http://127.0.0.1:8090'
const code = 'DEMO-JC-001'
const browser = await chromium.launch({
  channel: process.env.BROWSER_CHANNEL || undefined,
  headless: true,
  args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader'],
})
try {
  const page = await browser.newPage({ viewport: { width: 1440, height: 980 }, locale: 'zh-CN' })
  const errors = []
  page.on('pageerror', (e) => errors.push(e.message))
  await page.goto(origin + '/property')
  assert.equal(await page.title(), '晋城古名居管理系统')
  await page.locator('#login-user').fill(process.env.ADMIN_USERNAME || 'admin')
  await page.locator('#login-pass').fill(process.env.ADMIN_PASSWORD)
  await page.getByRole('button', { name: '登录工作台' }).click()
  await page.waitForURL('**/property')
  await page.getByPlaceholder('搜索名称、编号、位置或权属单位').fill(code)
  await page.getByRole('button', { name: '查询', exact: true }).click()
  const row = page.getByRole('row').filter({ hasText: code })
  await row.getByRole('button', { name: '编辑' }).click()
  const dialog = page.getByRole('dialog')
  const newDescription = '浏览器验收 ' + new Date().toISOString()
  await dialog.locator('textarea').fill(newDescription)
  await dialog.getByRole('button', { name: '保存产权记录' }).click()
  await dialog.waitFor({ state: 'hidden' })
  await page.reload()
  await page.getByPlaceholder('搜索名称、编号、位置或权属单位').fill(code)
  await page.getByRole('button', { name: '查询', exact: true }).click()
  await row.getByRole('button', { name: '详情' }).click()
  await page.getByText(newDescription, { exact: true }).waitFor()
  await page.keyboard.press('Escape')
  const routes = [
    'home',
    'messages',
    'property',
    'changes',
    'resources',
    'downloads',
    'directories',
    'upload',
    'publish',
    'hazards',
    'report',
    'review',
    'rectify',
    'accept',
    'overview',
    'guardians',
    'users',
    'roles',
    'audits',
  ]
  for (const route of routes) {
    await page.goto(origin + '/' + route)
    await page.locator('main h1').waitFor()
    await page.waitForLoadState('networkidle')
    assert.equal(await page.locator('.error-box').count(), 0, route + ' 页面应加载成功')
  }
  console.log('通过：19 个工作台入口均从真实 API 加载。')
  await page.goto(origin + '/archives')
  await page.waitForURL('**/property')
  assert.equal(await page.getByRole('link', { name: '档案管理', exact: true }).count(), 0)
  await page.goto(origin + '/guardians')
  await page.getByLabel('组织概览').getByText('登记文保员', { exact: true }).waitFor()
  await page.getByRole('heading', { name: '市县乡行政体系' }).waitFor()
  if (process.env.EVIDENCE_DIR) {
    await mkdir(process.env.EVIDENCE_DIR, { recursive: true })
    await page.screenshot({ path: join(process.env.EVIDENCE_DIR, 'organization.png') })
  }
  await page.goto(origin + '/directories')
  await page.getByLabel('目录资源概览').getByText('已上架资源', { exact: true }).waitFor()
  await page.getByRole('treeitem', { name: /文献资料/ }).click()
  await page.getByRole('heading', { name: '文献资料' }).waitFor()
  await page.getByRole('heading', { name: '直接挂接资源' }).waitFor()
  if (process.env.EVIDENCE_DIR)
    await page.screenshot({ path: join(process.env.EVIDENCE_DIR, 'catalog.png') })
  await page.goto(origin + '/overview')
  await page.getByLabel('资源概况').getByText('登记文保员', { exact: true }).waitFor()
  await page.getByRole('heading', { name: '最新隐患动态' }).waitFor()
  await page.getByRole('button', { name: '全屏', exact: true }).click()
  await page.getByRole('button', { name: '退出全屏', exact: true }).click()
  console.log('通过：旧档案入口跳转、组织概览、编目节点卡片及资源大屏全屏操作。')

  await page.getByRole('button', { name: /^阳城县，[0-9]+ 条产权记录$/ }).click()
  await page
    .getByLabel('选择地图档案')
    .getByRole('option', { name: /阳城县 ·/ })
    .waitFor({ state: 'attached' })
  await page.getByLabel('选择地图档案').selectOption({ label: '演示 · 松风院' })
  await page.locator('.map3d-info').getByRole('heading', { name: '演示 · 松风院' }).waitFor()
  await page.getByRole('link', { name: '查看产权详情 →' }).click()
  await page.waitForURL('**/property?recordId=*')
  await page
    .getByRole('dialog', { name: '产权详情' })
    .getByRole('heading', { name: '演示 · 松风院' })
    .waitFor()
  await page.getByRole('link', { name: '在地图中查看' }).click()
  await page.waitForURL('**/overview?propertyId=*')
  await page.locator('.map3d-info').getByRole('heading', { name: '演示 · 松风院' }).waitFor()
  console.log('通过：区县标注筛选与地图、产权台账的双向定位。')
  if (process.env.EVIDENCE_DIR)
    await page.screenshot({ path: join(process.env.EVIDENCE_DIR, 'overview.png') })
  await page.getByRole('tab', { name: '院落模型' }).click()
  await page.locator('.model-stage[data-ready=true] canvas').waitFor()
  const model = await page.request.get(origin + '/models/courtyard.glb')
  const bytes = await model.body()
  assert.equal(bytes.toString('ascii', 0, 4), 'glTF')
  assert.equal(bytes.readUInt32LE(8), bytes.length)
  assert.ok(JSON.parse(bytes.toString('utf8', 20, 20 + bytes.readUInt32LE(12))).nodes.length > 100)
  await page.getByRole('button', { name: '复位视角' }).click()
  if (process.env.EVIDENCE_DIR) {
    await mkdir(process.env.EVIDENCE_DIR, { recursive: true })
    await page
      .locator('.model-panel')
      .screenshot({ path: join(process.env.EVIDENCE_DIR, 'courtyard.png') })
  }
  console.log('通过：真实点位选择、WebGL 院落渲染与 GLB 文件检查。')
  await verifyHazardReview(page, browser, origin)
  await verifyPermissions(page, browser, origin)
  await page.goto(origin + '/home')
  await page.getByRole('heading', { name: '古名居保护工作台' }).waitFor()
  await page.waitForLoadState('networkidle')
  if (process.env.EVIDENCE_DIR) {
    await mkdir(process.env.EVIDENCE_DIR, { recursive: true })
    await page.screenshot({ path: join(process.env.EVIDENCE_DIR, 'workbench.png') })
  }
  await page.setViewportSize({ width: 390, height: 844 })
  await page.getByRole('button', { name: '打开菜单' }).click()
  await page
    .getByRole('navigation', { name: '主导航' })
    .getByRole('link', { name: '产权台账' })
    .click()
  await page.waitForURL('**/property')
  assert.ok(
    await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1),
    '窄屏不应横向溢出',
  )
  await page.setViewportSize({ width: 1440, height: 980 })
  await page.getByRole('button', { name: /系统管理员/ }).click()
  await page.getByText('退出登录', { exact: true }).click()
  await page.waitForURL('**/login')
  await page.goto(origin + '/users')
  await page.locator('#login-user').waitFor()
  assert.equal(new URL(page.url()).pathname, '/login')
  assert.deepEqual(errors, [])
  console.log('通过：真实浏览器登录、档案检索、编辑保存、刷新后查看详情、工作台和退出。')
} finally {
  await browser.close()
}
