import assert from 'node:assert/strict'
import { mkdir } from 'node:fs/promises'
import path from 'node:path'
import { chromium } from 'playwright'

const artifactsDir = path.join(import.meta.dirname, 'artifacts')

// Browser checks use mocked HTTP only; they never change account or business data.
const origin = process.env.REQUIREMENT_UI_URL || 'http://127.0.0.1:5179'
const browser = await chromium.launch({ headless: true })
const user = {
  id: 2,
  userCode: 'requester',
  userName: 'requester',
  nickname: '业务提出人',
  email: 'requester@example.com',
  roles: ['USER'],
  permissions: [],
  avatarUrl: '',
}
const administrator = { ...user, id: 1, userCode: 'admin', nickname: '上帝管理员', roles: ['SUPER_ADMIN'], permissions: ['admin:access', ...['read','create','organize','assign','plan','develop','close','comment'].map(action => 'requirement:' + action)] }
const labels = {
  DRAFT: '待整理',
  CONFIRMING: '待确认',
  ASSESSING: '待评估',
  SCHEDULING: '待排期',
  DEVELOPING: '开发中',
  ACCEPTING: '待验收',
  COMPLETED: '已完成',
  REJECTED: '已驳回',
  CANCELLED: '已取消',
}
const transitions = {
  confirm: 'ASSESSING',
  revise: 'DRAFT',
  assess: 'SCHEDULING',
  start: 'DEVELOPING',
  deliver: 'ACCEPTING',
  accept: 'COMPLETED',
  return: 'DEVELOPING',
  cancel: 'CANCELLED',
  reject: 'REJECTED',
}
let item
const versions = [],
  records = [],
  actions = []
let draft
let fileCount = 0
let conflict = false
const base = '/admin/dashboard/requirements'
const now = '2026-12-06 12:00:00'
function available(admin) {
  if (!item || ['COMPLETED', 'REJECTED', 'CANCELLED'].includes(item.status)) return []
  const result = ['comment']
  if (admin) {
    result.push('draft', 'publish', 'metadata', 'cancel')
    if (['DRAFT', 'CONFIRMING', 'ASSESSING', 'SCHEDULING'].includes(item.status)) result.push('reject')
    if (item.status === 'ASSESSING') result.push('assess')
    if (item.status === 'SCHEDULING') result.push('schedule', 'start')
    if (item.status === 'DEVELOPING') result.push('progress', 'deliver')
  } else {
    if (item.status === 'CONFIRMING') result.push('confirm', 'revise')
    if (item.status === 'ACCEPTING') result.push('accept', 'return')
    if (['DRAFT', 'CONFIRMING', 'ASSESSING', 'SCHEDULING'].includes(item.status)) result.push('cancel')
  }
  return result
}
async function session(profile) {
  const context = await browser.newContext()
  const page = await context.newPage()
  const errors = []
  page.on('pageerror', (error) => errors.push(error.message))
  await context.addInitScript((profile) => {
    for (const scope of ['front', 'admin']) {
      localStorage.setItem(`kite_${scope}_token`, 'browser-test')
      localStorage.setItem(`kite_${scope}_auth_session`, JSON.stringify(profile))
    }
  }, profile)
  await context.route('**/api/**', async (route) => {
    const request = route.request(),
      path = new URL(request.url()).pathname
    const management = path.startsWith('/api/admin/requirements')
    const suffix = path.replace(/^\/api\/(admin\/)?requirements/, '')
    let data = null
    if (path === '/api/user/info') data = profile
    else if (path.includes('/requirements')) {
      if (management && !profile.roles.includes('SUPER_ADMIN'))
        return route.fulfill({ status: 403, json: { code: 403, message: '禁止访问', data: null } })
      if (suffix === '/statistics') data = Object.fromEntries(Object.keys(labels).map((status) => [status, item?.status === status ? 1 : 0]))
      else if (suffix === '/members')
        data = [
          { id: 1, name: '上帝管理员', organizer: true, developer: true },
          { id: 2, name: '业务提出人', organizer: false, developer: false },
        ]
      else if (suffix === '/attachments') data = ++fileCount
      else if (suffix === '' && request.method() === 'GET') data = { records: item ? [item] : [], total: item ? 1 : 0 }
      else if (suffix === '' && request.method() === 'POST') {
        const body = request.postDataJSON()
        item = {
          id: 101,
          number: 'REQ-101',
          ...body,
          originalDescription: body.description,
          requesterId: 2,
          requesterName: '业务提出人',
          registrarId: profile.id,
          source: body.oral ? 'ORAL' : 'ONLINE',
          status: 'DRAFT',
          priority: 'P2',
          progress: 0,
          revision: 0,
          publishedVersion: 0,
          confirmedVersion: 0,
          createTime: now,
          updateTime: now,
        }
        data = item.id
      } else if (/\/101\/(draft|versions)$/.test(suffix)) {
        const body = request.postDataJSON()
        assert.equal('id' in body, false)
        assert.equal('published' in body, false)
        if (conflict) return route.fulfill({ status: 409, json: { code: 409, message: '工单已更新，请刷新后重试', data: null } })
        item.revision++
        if (suffix.endsWith('/draft')) draft = body
        else {
          versions.unshift({ ...body, versionNumber: ++item.publishedVersion, published: true, updateBy: 1, updateTime: now })
          draft = null
          item.status = 'CONFIRMING'
          item.ownerId = 1
          item.ownerName = '上帝管理员'
        }
      } else if (suffix.includes('/actions/')) {
        const action = suffix.split('/').at(-1),
          body = request.postDataJSON()
        actions.push({ action, body, admin: management })
        assert.equal(body.revision, item.revision)
        if (['confirm', 'accept', 'return', 'revise'].includes(action)) assert.equal(body.versionNumber, item.publishedVersion)
        item.revision++
        if (transitions[action]) item.status = transitions[action]
        if (action === 'confirm') item.confirmedVersion = item.publishedVersion
        for (const field of ['plannedStart', 'plannedEnd', 'developerId', 'estimatedDays']) if (body[field] != null) item[field] = body[field]
        if (action === 'schedule') item.developerName = '上帝管理员'
        if (action === 'start') item.actualStart = '2026-12-06 09:00:00'
        if (action === 'deliver') {
          item.progress = 100
          item.actualEnd = now
        }
        if (action === 'return') item.actualEnd = null
        records.unshift({
          id: records.length + 1,
          kind:
            action === 'comment'
              ? 'COMMENT'
              : ['accept', 'return'].includes(action)
                ? 'ACCEPTANCE'
                : ['assess', 'schedule', 'start', 'progress', 'deliver'].includes(action)
                  ? 'DEVELOPMENT'
                  : 'EVENT',
          action,
          content: body.content,
          operatorName: profile.nickname,
          createTime: now,
          versionNumber: item.publishedVersion,
        })
      } else if (suffix === '/101')
        data = { requirement: item, draft: management ? draft : null, versions, records, attachments: [], actions: available(management) }
    }
    return route.fulfill({ json: { code: 200, message: '成功', data } })
  })
  return { context, page, errors }
}
const field = (scope, label) =>
  scope
    .locator('.el-form-item__label')
    .filter({ hasText: new RegExp(`^${label}$`) })
    .locator('..')
async function reload(page, path) {
  await page.goto(origin + path)
  await page.getByRole('heading', { name: item.title, exact: true, level: 1 }).waitFor()
}
async function action(page, name, content, setup) {
  await page.getByRole('button', { name, exact: true }).first().click()
  const dialog = page.getByRole('dialog').filter({ visible: true })
  if (content) await dialog.locator('textarea').fill(content)
  if (setup) await setup(dialog)
  await dialog.getByRole('button', { name, exact: true }).click()
  try {
    await dialog.waitFor({ state: 'hidden', timeout: 10000 })
  } catch (error) {
    console.error('Dialog failed:', await page.locator('body').innerText(), 'Actions:', JSON.stringify(actions))
    throw error
  }
}
try {
  const front = await session(user),
    admin = await session(administrator)
  await front.page.goto(origin + '/requirements/new')
  await field(front.page, '需求标题').locator('input').fill('报表导出需求')
  await field(front.page, '原始需求描述').locator('textarea').fill('需要导出业务报表，避免手工复制数据。')
  await front.page.locator('input[type=file]').setInputFiles({ name: '说明.txt', mimeType: 'text/plain', buffer: Buffer.from('业务附件') })
  await front.page.getByText('说明.txt', { exact: true }).waitFor()
  await front.page.getByRole('button', { name: '提交需求', exact: true }).click()
  await front.page.waitForURL('**/requirements/101')
  assert.equal(fileCount, 1)
  assert.equal(await front.page.getByRole('button', { name: '整理需求', exact: true }).count(), 0)

  await reload(admin.page, base + '/101')
  await admin.page.getByRole('button', { name: '整理需求', exact: true }).click()
  const drawer = admin.page.getByRole('dialog', { name: '整理正式需求' })
  await field(drawer, '功能需求').locator('textarea').fill('支持导出当前筛选结果。')
  await field(drawer, '验收标准').locator('textarea').fill('导出文件包含所有筛选记录，字段和页面保持一致。')
  for (const [label, value] of Object.entries({
    业务背景: '每周需要汇总业务报表，手工复制耗时且容易遗漏。',
    需求目标: '减少重复操作，提高数据整理效率。',
    使用角色: '业务人员',
    使用场景: '在业务报表页完成筛选后下载数据。',
    业务规则: '导出范围遵循当前筛选条件和用户数据权限。',
    异常情况: '无数据时提示空结果；导出失败时提供重试反馈。',
  }))
    await field(drawer, label).locator('textarea').fill(value)
  conflict = true
  await drawer.getByRole('button', { name: '保存草稿', exact: true }).click()
  await admin.page.getByText('工单已更新，请刷新后重试', { exact: true }).waitFor()
  assert.equal(await field(drawer, '功能需求').locator('textarea').inputValue(), '支持导出当前筛选结果。')
  conflict = false
  await drawer.getByRole('button', { name: '发布并发起确认', exact: true }).click()
  await drawer.waitFor({ state: 'hidden' })
  await reload(front.page, '/requirements/101')
  await action(front.page, '确认需求')
  await reload(admin.page, base + '/101')
  await action(admin.page, '完成评估', '预计一天，无额外风险。', async (dialog) => {
    await dialog.getByRole('spinbutton').fill('1')
  })
  await action(admin.page, '保存排期', null, async (dialog) => {
    await field(dialog, '开发负责人').locator('.el-select').click()
    await admin.page.getByRole('option', { name: '上帝管理员', exact: true }).click()
    await field(dialog, '计划开始日期').locator('input').fill('2026-12-07')
    await field(dialog, '计划开始日期').locator('input').press('Enter')
    await field(dialog, '计划完成日期').locator('input').fill('2026-12-08')
    await field(dialog, '计划完成日期').locator('input').press('Enter')
  })
  await action(admin.page, '开始开发')
  await admin.page.getByRole('button', { name: '整理需求', exact: true }).click()
  await field(drawer, '功能需求').locator('textarea').fill('支持导出当前筛选结果，并保留筛选条件说明。')
  await field(drawer, '发布 / 变更原因').locator('textarea').fill('业务补充导出说明要求。')
  await drawer.getByRole('button', { name: '发布并发起确认', exact: true }).click()
  await drawer.waitFor({ state: 'hidden' })
  assert.equal(item.status, 'CONFIRMING')
  assert.equal(await admin.page.getByRole('button', { name: '提交验收', exact: true }).count(), 0)
  await reload(front.page, '/requirements/101')
  await action(front.page, '确认需求')
  await reload(admin.page, base + '/101')
  await action(admin.page, '完成评估', '变更不影响原定排期。')
  await action(admin.page, '开始开发')
  await action(admin.page, '提交验收', '报表导出已完成，请检查字段。')
  await reload(front.page, '/requirements/101')
  await action(front.page, '验收不通过', '缺少客户名称字段。')
  await reload(admin.page, base + '/101')
  await action(admin.page, '提交验收', '已补充客户名称字段。')
  await reload(front.page, '/requirements/101')
  await action(front.page, '验收通过', '验收通过。')
  await front.page.getByText('已完成', { exact: true }).first().waitFor()
  assert.equal(await front.page.getByRole('button', { name: '发表评论', exact: true }).count(), 0)
  assert.deepEqual(
    actions.map((item) => item.action),
    ['confirm', 'assess', 'schedule', 'start', 'confirm', 'assess', 'start', 'deliver', 'return', 'deliver', 'accept'],
  )
  await mkdir(artifactsDir, { recursive: true })
  await front.page.locator('.el-message').first().waitFor({ state: 'hidden' })
  await front.page.screenshot({ path: path.join(artifactsDir, 'requirement-front-detail.png'), fullPage: true })
  await reload(admin.page, base + '/101')
  await admin.page.getByRole('tab', { name: '版本与操作记录' }).click()
  await admin.page.getByRole('heading', { name: '历史版本与字段差异' }).waitFor()
  await admin.page.screenshot({ path: path.join(artifactsDir, 'requirement-admin-detail.png'), fullPage: true })
  await front.page.setViewportSize({ width: 390, height: 844 })
  await front.page.screenshot({ path: path.join(artifactsDir, 'requirement-mobile-detail.png'), fullPage: true })
  assert.equal(await front.page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth), false)
  await admin.page.goto(origin + base)
  await admin.page.getByRole('heading', { name: '需求工单工作台' }).waitFor()
  await admin.page.getByRole('link', { name: /REQ-101/ }).waitFor()
  await admin.page.screenshot({ path: path.join(artifactsDir, 'requirement-admin-list.png'), fullPage: true })
  await front.page.goto(origin + '/requirements')
  await front.page.getByRole('heading', { name: '我的需求工单' }).waitFor()
  await front.page.getByRole('link', { name: /REQ-101/ }).waitFor()
  const restricted = await session({ ...user, roles: ['EDITOR'], permissions: ['admin:access', 'feature:read'] })
  await restricted.page.goto(origin + base)
  await restricted.page.waitForURL('**/admin/forbidden')
  assert.deepEqual([...front.errors, ...admin.errors, ...restricted.errors], [])
  await Promise.all([front.context.close(), admin.context.close(), restricted.context.close()])
  console.log(
    'Requirement browser checks passed: submission, attachment, conflict preservation, version reconfirmation, delivery, failed acceptance, completion, role boundary and mobile layout.',
  )
} finally {
  await browser.close()
}
