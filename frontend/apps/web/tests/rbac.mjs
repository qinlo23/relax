import assert from 'node:assert/strict'
import { mkdir } from 'node:fs/promises'
import path from 'node:path'
import { chromium } from 'playwright'

const artifactsDir = path.join(import.meta.dirname, 'artifacts')

// UI policy tests mock HTTP and never change real accounts or grants.
const origin = process.env.RBAC_UI_URL || 'http://127.0.0.1:5179'
const browser = await chromium.launch({ headless: true })
const requirementPermissions = ['read', 'create', 'organize', 'assign', 'plan', 'develop', 'close', 'comment'].map(
  (action) => `requirement:${action}`
)
const baseUser = {
  id: 3,
  userName: 'admin',
  nickname: '普通管理员',
  userCode: 'admin',
  email: 'admin@example.com',
  avatarUrl: '',
  roles: ['ADMIN'],
  permissions: ['admin:access', 'dashboard:read', ...requirementPermissions],
}
const roleList = [
  { id: 1, roleCode: 'SUPER_ADMIN', roleName: '上帝管理员', builtIn: true, permissionsEditable: false, enabled: true },
  { id: 2, roleCode: 'USER', roleName: '普通用户', builtIn: true, permissionsEditable: false, enabled: true },
  { id: 3, roleCode: 'ADMIN', roleName: '普通管理员', builtIn: true, permissionsEditable: true, enabled: true },
  { id: 4, roleCode: 'READER', roleName: '工单只读人员', builtIn: false, permissionsEditable: true, enabled: true },
]
const item = {
  id: 101,
  number: 'REQ-101',
  title: '业务报表导出',
  type: 'FEATURE',
  originalDescription: '需要导出业务报表。',
  requesterId: 2,
  requesterName: '业务用户',
  registrarId: 2,
  source: 'ONLINE',
  status: 'DEVELOPING',
  priority: 'P2',
  progress: 30,
  revision: 5,
  publishedVersion: 1,
  confirmedVersion: 1,
  ownerName: '普通管理员',
  developerName: '普通管理员',
  createTime: '2026-12-06 09:00:00',
  updateTime: '2026-12-06 12:00:00',
}
const audit = {
  id: 10,
  operatorId: 1,
  operatorName: '上帝管理员',
  action: 'ROLE_PERMISSIONS',
  targetType: 'ROLE',
  targetId: 3,
  beforeValue: JSON.stringify(['admin:access', 'requirement:read']),
  afterValue: JSON.stringify(['admin:access', ...requirementPermissions]),
  traceId: 'rbac-ui-review',
  createTime: '2026-12-06 12:00:00',
}
const pageData = (records) => ({ records, total: records.length, currentPage: 1, pageSize: 20, totalPage: 1 })
async function session(profile) {
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } })
  const page = await context.newPage()
  const errors = [],
    requests = []
  let expire = false
  page.on('pageerror', (error) => errors.push(error.message))
  await context.addInitScript((profile) => {
    for (const scope of ['front', 'admin']) {
      localStorage.setItem(`kite_${scope}_token`, 'rbac-ui-test')
      localStorage.setItem(`kite_${scope}_auth_session`, JSON.stringify(profile))
    }
  }, profile)
  await context.route('**/api/**', async (route) => {
    const request = route.request(),
      url = new URL(request.url()),
      path = url.pathname
    const payload = request.postData() ? request.postDataJSON() : null
    requests.push({ path, method: request.method(), payload, query: Object.fromEntries(url.searchParams) })
    if (expire && path.startsWith('/api/admin/requirements'))
      return route.fulfill({ status: 401, json: { code: 401002, message: '授权已变更，请重新登录', data: null } })
    let data = []
    if (path === '/api/user/info') data = profile
    else if (path === '/api/admin/requirements') data = pageData([item])
    else if (path === '/api/admin/requirements/statistics') data = { DEVELOPING: 1 }
    else if (path === '/api/admin/requirements/members') data = [{ id: 3, name: '普通管理员', organizer: true, developer: true }]
    else if (path === '/api/admin/requirements/101') {
      const actions = []
      if (profile.permissions.includes('requirement:organize')) actions.push('draft', 'publish')
      if (profile.permissions.includes('requirement:develop')) actions.push('progress', 'deliver')
      if (profile.permissions.includes('requirement:comment')) actions.push('comment')
      if (profile.permissions.includes('requirement:assign')) actions.push('metadata')
      if (profile.permissions.includes('requirement:close')) actions.push('cancel')
      data = { requirement: item, versions: [], records: [], attachments: [], actions }
    } else if (path === '/api/admin/user-do')
      data = pageData([
        { ...baseUser, username: 'admin', id: 3, roles: [roleList[2]], status: 0, manageable: false },
        { ...baseUser, username: 'business-user', id: 2, roles: [roleList[1]], status: 0, manageable: true },
      ])
    else if (path === '/api/admin/role-do') data = roleList
    else if (path === '/api/admin/role-do/permissions')
      data = [
        { code: 'admin:access', name: '进入后台', module: '后台' },
        ...requirementPermissions.map((code) => ({ code, name: code === 'requirement:develop' ? '开发及交付' : code, module: '需求工单' })),
      ]
    else if (path === '/api/admin/role-do/3/permissions') data = request.method() === 'GET' ? ['admin:access', 'requirement:read'] : null
    else if (path === '/api/admin/authorization-audits') data = pageData([audit])
    else if (path === '/api/public/hero-video/active') data = null
    return route.fulfill({ json: { code: 200, message: '成功', data } })
  })
  return {
    page,
    context,
    errors,
    requests,
    expire: () => {
      expire = true
    },
  }
}
const sessions = []
try {
  const admin = await session(baseUser)
  sessions.push(admin)
  await admin.page.goto(origin + '/admin/dashboard/requirements')
  await admin.page.getByRole('heading', { name: '需求工单工作台' }).waitFor()
  assert.equal(await admin.page.getByRole('link', { name: '角色管理', exact: true }).count(), 0)
  assert.equal(await admin.page.getByRole('link', { name: '授权审计', exact: true }).count(), 0)
  assert.equal(await admin.page.getByRole('link', { name: '用户管理', exact: true }).count(), 0)
  await admin.page.getByRole('button', { name: '登记需求', exact: true }).waitFor()
  await admin.page.goto(origin + '/admin/dashboard/roles')
  await admin.page.waitForURL('**/admin/forbidden')
  await admin.page.goto(origin + '/admin/dashboard/authorization-audit')
  await admin.page.waitForURL('**/admin/forbidden')
  console.log('PASS ordinary admin default scope, reserved routes and menus')

  const reader = await session({ ...baseUser, roles: ['READER'], nickname: '工单只读人员', permissions: ['admin:access', 'requirement:read'] })
  sessions.push(reader)
  await reader.page.goto(origin + '/admin/dashboard/requirements')
  await reader.page.getByRole('heading', { name: '需求工单工作台' }).waitFor()
  assert.equal(await reader.page.getByRole('button', { name: '登记需求', exact: true }).count(), 0)
  await reader.page.goto(origin + '/admin/dashboard/requirements/101')
  await reader.page.getByRole('heading', { name: item.title, level: 1 }).waitFor()
  for (const name of ['整理需求', '提交验收', '取消工单', '发表评论'])
    assert.equal(await reader.page.getByRole('button', { name, exact: true }).count(), 0)
  await mkdir(artifactsDir, { recursive: true })
  await reader.page.screenshot({ path: path.join(artifactsDir, 'rbac-readonly-requirement.png'), fullPage: true, animations: 'disabled' })
  console.log('PASS read-only custom role has no mutation controls')

  const developer = await session({ ...baseUser, roles: ['DEVELOPER'], permissions: ['admin:access', 'requirement:read', 'requirement:develop'] })
  sessions.push(developer)
  await developer.page.goto(origin + '/admin/dashboard/requirements/101')
  await developer.page.getByRole('button', { name: '提交验收', exact: true }).waitFor()
  assert.equal(await developer.page.getByRole('button', { name: '整理需求', exact: true }).count(), 0)
  assert.equal(await developer.page.getByRole('button', { name: '取消工单', exact: true }).count(), 0)
  console.log('PASS development capability does not imply organizing or closing')

  const userAdmin = await session({
    ...baseUser,
    permissions: ['admin:access', 'user:read', 'user:update', 'user:delete', 'user:status', 'user:reset-password'],
  })
  sessions.push(userAdmin)
  await userAdmin.page.goto(origin + '/admin/dashboard/users')
  const protectedRow = userAdmin.page.locator('tr').filter({ hasText: '普通管理员' }).filter({ hasText: '受保护账号' })
  await protectedRow.first().waitFor()
  for (const name of ['编辑', '重置密码', '封禁', '删除', '分配角色'])
    assert.equal(await protectedRow.first().getByRole('button', { name, exact: true }).count(), 0)
  const normalRow = userAdmin.page.locator('tr').filter({ hasText: 'business-user' })
  await normalRow.getByRole('button', { name: '编辑', exact: true }).waitFor()
  assert.equal(
    userAdmin.requests.some((request) => request.path === '/api/admin/role-do'),
    false
  )
  console.log('PASS protected account controls and ordinary-user management')

  const superAdmin = await session({ ...baseUser, id: 1, roles: ['SUPER_ADMIN'], nickname: '上帝管理员' })
  sessions.push(superAdmin)
  await superAdmin.page.goto(origin + '/admin/dashboard/roles')
  const adminRoleRow = superAdmin.page.locator('tr').filter({ hasText: '普通管理员' })
  await adminRoleRow.getByRole('button', { name: '配置权限', exact: true }).waitFor()
  assert.equal(await adminRoleRow.getByRole('button', { name: '禁用', exact: true }).count(), 0)
  assert.equal(await adminRoleRow.getByRole('button', { name: '删除', exact: true }).count(), 0)
  assert.equal(
    await superAdmin.page.locator('tr').filter({ hasText: '上帝管理员' }).getByRole('button', { name: '配置权限', exact: true }).count(),
    0
  )
  await adminRoleRow.getByText('内置角色', { exact: true }).waitFor()
  await superAdmin.page.screenshot({ path: path.join(artifactsDir, 'rbac-roles.png'), fullPage: true, animations: 'disabled' })
  await adminRoleRow.getByRole('button', { name: '配置权限', exact: true }).click()
  const dialog = superAdmin.page.getByRole('dialog', { name: '配置权限：普通管理员' })
  await dialog.getByText('开发及交付', { exact: true }).click()
  assert.equal(await dialog.getByRole('checkbox', { name: '开发及交付', exact: true }).isChecked(), true)
  await dialog.getByRole('button', { name: '保存', exact: true }).click()
  await dialog.waitFor({ state: 'hidden' })
  const grant = superAdmin.requests.find((request) => request.path === '/api/admin/role-do/3/permissions' && request.method === 'PUT')
  assert.ok(grant.payload.permissions.includes('requirement:develop'))
  console.log('PASS built-in ADMIN permissions editable while lifecycle remains protected')

  await superAdmin.page.goto(origin + '/admin/dashboard/authorization-audit')
  await superAdmin.page.getByRole('button', { name: '查看差异', exact: true }).click()
  const auditDialog = superAdmin.page.getByRole('dialog', { name: '授权变更详情' })
  await auditDialog.getByRole('heading', { name: '修改前' }).waitFor()
  assert.equal(await auditDialog.locator('pre').count(), 2)
  assert.ok((await auditDialog.locator('pre').last().innerText()).includes('requirement:develop'))
  await superAdmin.page.screenshot({ path: path.join(artifactsDir, 'rbac-authorization-audit.png'), fullPage: true, animations: 'disabled' })
  await auditDialog.locator('.el-dialog__headerbtn').click()
  await auditDialog.waitFor({ state: 'hidden' })
  await superAdmin.page.locator('.el-form-item').filter({ hasText: '目标编号' }).getByRole('spinbutton').fill('3')
  await Promise.all([
    superAdmin.page.waitForResponse(
      (response) => response.url().includes('/api/admin/authorization-audits') && new URL(response.url()).searchParams.get('targetId') === '3'
    ),
    superAdmin.page.getByRole('button', { name: '查询', exact: true }).click(),
  ])
  console.log('PASS read-only audit page, diffs and target filters')

  reader.expire()
  await reader.page.getByRole('button', { name: '刷新工单', exact: true }).click()
  await reader.page.waitForURL('**/admin/login?**')
  assert.equal(await reader.page.evaluate(() => localStorage.getItem('kite_admin_token')), null)
  console.log('PASS revoked authorization removes stale session')
  assert.deepEqual(
    sessions.flatMap((session) => session.errors),
    []
  )
} finally {
  await Promise.all(sessions.map((session) => session.context.close()))
  await browser.close()
}
