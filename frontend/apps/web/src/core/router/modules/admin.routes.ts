import type { RouteRecordRaw } from 'vue-router'
import { ALL_ADMIN_MENU_ITEMS } from '@/modules/admin/constants/menu'
import AdminLayout from '@/layouts/AdminLayout.vue'

const adminRoutes: RouteRecordRaw[] = [
  {
    path: '/admin',
    component: AdminLayout,
    meta: {
      requiresAuth: true,
      permission: 'admin:access',
    },
    children: [
      {
        path: '',
        redirect: '/admin/dashboard/overview',
      },
      {
        path: 'dashboard',
        children: [
          { path: 'authorization-audit', name: 'admin-authorization-audit', component: () => import('@/modules/admin/pages/AuthorizationAuditPage.vue') },
          { path: 'requirements', name: 'admin-requirements', component: () => import('@/modules/requirement/pages/RequirementListPage.vue') },
          { path: 'requirements/:id', name: 'admin-requirement-detail', component: () => import('@/modules/requirement/pages/RequirementDetailPage.vue') },
          {
            path: '',
            redirect: 'overview',
          },
          {
            path: 'overview',
            name: 'admin-home-dashboard',
            component: () => import('@/modules/admin/pages/DashboardOverviewPage.vue'),
          },
          {
            path: 'content',
            name: 'admin-content',
            component: () => import('@/modules/admin/pages/ContentPage.vue'),
          },
          {
            path: 'users',
            name: 'admin-users',
            component: () => import('@/modules/admin/pages/UsersPage.vue'),
          },
          {
            path: 'roles',
            name: 'admin-roles',
            component: () => import('@/modules/admin/pages/RolesPage.vue'),
          },
          {
            path: 'spotlight',
            name: 'admin-spotlight',
            component: () => import('@/modules/admin/pages/SpotlightPage.vue'),
          },
          {
            path: 'features',
            name: 'admin-features',
            component: () => import('@/modules/admin/pages/FeaturesPage.vue'),
          },
          {
            path: 'hero-video',
            name: 'admin-hero-video',
            component: () => import('@/modules/admin/pages/HeroVideoPage.vue'),
          },
          {
            path: 'menu-item',
            name: 'admin-menu-item',
            component: () => import('@/modules/admin/pages/MenuItemPage.vue'),
          },
          {
            path: 'settings',
            name: 'admin-settings',
            component: () => import('@/modules/admin/pages/SettingsPage.vue'),
          },
        ],
      },
    ],
  },
]

const dashboardRoutes = adminRoutes[0]?.children?.find(route => route.path === 'dashboard')
for (const page of dashboardRoutes?.children ?? []) {
  if (!page.path) continue
  const menu = ALL_ADMIN_MENU_ITEMS.find(item => item.path === `/admin/dashboard/${page.path === 'requirements/:id' ? 'requirements' : page.path}`)
  Object.assign(page, { meta: { permission: menu?.permission ?? 'admin:unconfigured', role: menu?.role } })
}
export default adminRoutes