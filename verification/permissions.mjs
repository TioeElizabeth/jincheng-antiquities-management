import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'

// 两个独立浏览器上下文分别扮演管理员和普通用户，用实际管理表单变更权限。
export async function verifyPermissions(admin, browser, origin) {
  const suffix = randomBytes(4).toString('hex')
  const username = 'ui_' + suffix
  const password = randomBytes(18).toString('hex')
  const roleName = '界面验收 ' + suffix
  const dialog = admin.getByRole('dialog')
  await admin.goto(origin + '/roles')
  await admin.getByRole('button', { name: '创建角色', exact: true }).click()
  await dialog.getByLabel('角色标识').fill('UI_' + suffix.toUpperCase())
  await dialog.getByLabel('角色名称').fill(roleName)
  await dialog.locator('.el-checkbox', { hasText: '档案、分类与产权台账' }).click()
  await dialog.getByRole('button', { name: '保存', exact: true }).click()
  await dialog.waitFor({ state: 'hidden' })

  await admin.goto(origin + '/users')
  await admin.getByRole('button', { name: '创建用户', exact: true }).click()
  await dialog.getByLabel('用户名').fill(username)
  await dialog.getByLabel('姓名').fill(roleName)
  await dialog.locator('input[type=password]').fill(password)
  await dialog.getByLabel('分配角色').press('ArrowDown')
  await admin.getByRole('option', { name: roleName, exact: true }).click()
  await dialog.getByRole('button', { name: '保存', exact: true }).click()
  await dialog.waitFor({ state: 'hidden' })

  const guest = await browser.newPage()
  try {
    await guest.goto(origin + '/property')
    await guest.locator('#login-user').fill(username)
    await guest.locator('#login-pass').fill(password)
    await guest.getByRole('button', { name: '登录工作台' }).click()
    await guest.waitForURL('**/property')
    await guest.getByPlaceholder('搜索名称、编号、位置或权属单位').waitFor()
    assert.equal(await guest.getByRole('button', { name: '新增产权记录' }).count(), 0)
    await guest.goto(origin + '/roles')
    await guest.getByText('暂无访问权限', { exact: true }).waitFor()

    await admin.goto(origin + '/roles')
    await admin
      .getByRole('row')
      .filter({ hasText: roleName })
      .getByRole('button', { name: '配置权限' })
      .click()
    await dialog.locator('.el-checkbox', { hasText: '档案、分类与产权台账' }).click()
    await dialog.locator('.el-checkbox', { hasText: '工作台、消息与资源总览' }).click()
    await dialog.getByRole('button', { name: '保存', exact: true }).click()
    await dialog.waitFor({ state: 'hidden' })
    await guest.goto(origin + '/property')
    await guest.getByText('暂无访问权限', { exact: true }).waitFor()
    await guest.goto(origin + '/home')
    await guest.getByRole('heading', { name: '古名居保护工作台' }).waitFor()
  } finally {
    await admin.goto(origin + '/users')
    await admin.getByPlaceholder('搜索用户名、姓名、手机或邮箱').fill(username)
    await admin.getByRole('button', { name: '查询', exact: true }).click()
    await admin
      .getByRole('row')
      .filter({ hasText: username })
      .getByRole('button', { name: '编辑', exact: true })
      .click()
    await dialog.locator('.el-switch__core').click()
    assert.equal(
      await dialog.getByRole('switch', { name: '启用账号' }).getAttribute('aria-checked'),
      'false',
    )
    await dialog.getByRole('button', { name: '保存', exact: true }).click()
    await dialog.waitFor({ state: 'hidden' })
  }
  await guest.goto(origin + '/home')
  await guest.locator('#login-user').waitFor()
  await guest.close()
  console.log('通过：浏览器创建角色和用户、隐藏未授权按钮、拒绝直接路由、已登录用户撤权与停用。')
}
