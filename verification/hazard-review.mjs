import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'

export async function verifyHazardReview(admin, browser, origin) {
  const suffix = randomBytes(4).toString('hex')
  const username = 'ui_reviewer_' + suffix
  const password = randomBytes(18).toString('hex')
  const actorName = '初审验收 ' + suffix
  const phone = '010-00000000'
  const avatar = 'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7'
  const token = await admin.evaluate(() => sessionStorage.getItem('jincheng.session'))
  async function adminApi(path, method = 'GET', data, status = 200) {
    const res = await admin.request.fetch(origin + '/api' + path, {
      method,
      data,
      headers: { Authorization: 'Bearer ' + token },
    })
    assert.equal(res.status(), status, method + ' ' + path)
    return (await res.json()).data
  }
  const roles = await adminApi('/system/roles')
  const profile = {
    displayName: actorName,
    roleId: roles.find((r) => r.code === 'STATION_CHIEF').id,
    enabled: true,
    phone,
    avatar,
  }
  const reviewerId = await adminApi('/system/users', 'POST', { ...profile, username, password })
  const reviewer = await browser.newPage({ viewport: { width: 1024, height: 900 } })
  try {
    const matches = await adminApi('/properties?keyword=DEMO-JC-001')
    const archiveId = matches.list[0].id
    const title = '隐患初审验收 ' + suffix
    const hazard = await adminApi('/cases', 'POST', {
      kind: 'HAZARD',
      archiveId,
      title,
      description: '验收记录',
      category: '环境风险',
      severity: '二级',
    })
    await admin.goto(origin + '/report?caseId=' + hazard.id)
    const authorDetail = admin.getByRole('dialog', { name: '事项详情' })
    await authorDetail.getByText('本人提交的事项须由另一名具备权限的文化站站长处理。').waitFor()
    assert.equal(await authorDetail.getByRole('button', { name: '通过审核' }).count(), 0)
    await adminApi(
      '/cases/' + hazard.id + '/actions',
      'POST',
      { action: 'APPROVE', note: '应拒绝自审' },
      403,
    )

    await reviewer.goto(origin + '/review')
    await reviewer.locator('#login-user').fill(username)
    await reviewer.locator('#login-pass').fill(password)
    await reviewer.getByRole('button', { name: '登录工作台' }).click()
    await reviewer.waitForURL('**/review')
    await reviewer
      .getByRole('row')
      .filter({ hasText: title })
      .getByRole('button', { name: '审核', exact: true })
      .click()
    const detail = reviewer.getByRole('dialog', { name: '事项详情' })
    await detail.getByRole('button', { name: '通过审核', exact: true }).click()
    await detail.locator('textarea').fill('材料齐全，提交上级复核。')
    await detail.getByRole('button', { name: '确认提交' }).click()
    await detail.waitFor({ state: 'hidden' })
    await admin.goto(origin + '/report?caseId=' + hazard.id)
    await authorDetail.getByText('待复核', { exact: true }).first().waitFor()
    const event = authorDetail.locator('.history-entry').filter({ hasText: actorName })
    await event.getByRole('link', { name: phone }).waitFor()
    await event.locator('img').waitFor()
    assert.equal(await authorDetail.locator('.history-arrow:visible').count(), 1)
    console.log('通过：本人上报提示、自审拒绝、文化站初审、流转头像电话和顺序箭头。')
  } finally {
    await reviewer.close()
    await adminApi('/system/users/' + reviewerId, 'PUT', { ...profile, enabled: false })
  }
}
