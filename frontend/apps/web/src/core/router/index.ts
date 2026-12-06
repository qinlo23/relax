import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { isAuthenticated, ensureAuthorization, onAuthChange, hasPermission, hasRole } from '@kite/platform/auth'
import { AUTH_SCOPE, authScopeForPath } from '@kite/platform/constants'
import { ALL_ADMIN_MENU_ITEMS, canAccessAdminMenu } from '@/modules/admin/constants/menu'
import adminRoutes from './modules/admin.routes'
import frontRoutes from './modules/front.routes'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/admin/login', name: 'admin-login', component: () => import('@/modules/admin/pages/LoginPage.vue') },
    { path: '/admin/forbidden', name: 'admin-forbidden', component: () => import('@/modules/admin/pages/ForbiddenPage.vue') },
    ...adminRoutes,
    { path: '/admin/:pathMatch(.*)*', component: () => import('@/modules/admin/pages/AdminNotFoundPage.vue'), meta: { requiresAuth: true } },
    ...frontRoutes, { path: '/:pathMatch(.*)*', component: () => import('@/modules/home/pages/NotFoundPage.vue') }],
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  },
})
/** Only recognized admin business routes can be used as a login return target. */
export function loginDestination(value: unknown): string {
  if (typeof value !== 'string' || !value.startsWith('/admin/') || value.includes('\\')) return '/admin'
  const url = new URL(value, window.location.origin)
  if (url.origin !== window.location.origin) return '/admin'
  const internal = url.pathname + url.search + url.hash
  const resolved = router.resolve(internal)
  if (!resolved.matched.some(record => record.meta.requiresAuth) || !resolved.name) return '/admin'
  if (resolved.matched.some(record => (typeof record.meta.permission === 'string' && !hasPermission(record.meta.permission)) || (typeof record.meta.role === 'string' && !hasRole(record.meta.role)))) return '/admin'
  return internal
}

const firstAllowed = () => ALL_ADMIN_MENU_ITEMS.find(canAccessAdminMenu)?.path
const loginRedirect = (fullPath: string) => ({ name: 'admin-login', query: { redirect: fullPath } })

router.beforeEach(async to => {
  if (authScopeForPath(to.path) !== AUTH_SCOPE) {
    window.location.assign(to.fullPath)
    return false
  }
  if (AUTH_SCOPE === 'admin') {
    if (to.name === 'admin-login' || to.name === 'admin-forbidden') return true
    try { await ensureAuthorization() } catch { return loginRedirect(to.fullPath) }
    if (!isAuthenticated()) return loginRedirect(to.fullPath)
    if (!hasPermission('admin:access') || !firstAllowed()) return { name: 'admin-forbidden' }
    if (to.matched.some(record => (typeof record.meta.permission === 'string' && !hasPermission(record.meta.permission)) || (typeof record.meta.role === 'string' && !hasRole(record.meta.role)))) {
      return to.name === 'admin-home-dashboard' ? firstAllowed()! : { name: 'admin-forbidden' }
    }
    return true
  }

  const protectedPage = to.matched.some(record => record.meta.requiresAuth)
  try { await ensureAuthorization() }
  catch { if (protectedPage) return { name: 'front-home' } }
  if (protectedPage && !isAuthenticated()) {
    ElMessage.warning('请先登录以访问此页面')
    return { name: 'front-home' }
  }
  return true
})
onAuthChange(() => {
  if (!isAuthenticated() && router.currentRoute.value.matched.some(record => record.meta.requiresAuth)) {
    void router.replace(AUTH_SCOPE === 'admin' ? loginRedirect(router.currentRoute.value.fullPath) : { name: 'front-home' })
  }
})
export default router
