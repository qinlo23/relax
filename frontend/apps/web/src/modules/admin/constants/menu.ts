import { hasPermission, hasRole } from '@kite/platform/auth'
import { DataAnalysis, Folder, Grid, House, Menu, Monitor, Picture, User, VideoCamera } from '@element-plus/icons-vue'

export interface AdminMenuItem {
  path: string
  label: string
  icon: unknown
  permission: string
  role?: string
}

export const ADMIN_MENU_ITEMS: AdminMenuItem[] = [
  { path: '/admin/dashboard/requirements', label: '需求工单', permission: 'requirement:read', icon: Folder },
  { path: '/admin/dashboard/overview', label: '控制台', permission: 'dashboard:read', icon: Monitor },
  { path: '/admin/dashboard/content', label: '内容管理', permission: 'content:read', icon: Folder },
  { path: '/admin/dashboard/users', label: '用户管理', permission: 'user:read', icon: User },
  { path: '/admin/dashboard/roles', label: '角色管理', permission: 'admin:access', role: 'SUPER_ADMIN', icon: DataAnalysis },
  { path: '/admin/dashboard/authorization-audit', label: '授权审计', permission: 'admin:access', role: 'SUPER_ADMIN', icon: DataAnalysis },
]

export const ADMIN_HOME_MENU_GROUP = {
  label: '首页展示',
  icon: House,
  items: [
    { path: '/admin/dashboard/spotlight', label: '焦点项目', permission: 'spotlight:read', icon: Picture },
    { path: '/admin/dashboard/features', label: '特性管理', permission: 'feature:read', icon: Grid },
    { path: '/admin/dashboard/hero-video', label: 'Hero 视频', permission: 'hero-video:read', icon: VideoCamera },
    { path: '/admin/dashboard/menu-item', label: '菜单管理', permission: 'menu-item:read', icon: Menu },
  ] satisfies AdminMenuItem[],
}

export const ALL_ADMIN_MENU_ITEMS: AdminMenuItem[] = [
  ...ADMIN_MENU_ITEMS,
  ...ADMIN_HOME_MENU_GROUP.items,
  { path: '/admin/dashboard/settings', label: '系统设置', permission: 'settings:read', icon: null },
]

/** 后台菜单同时遵循操作权限和可选的角色限制。 */
export const canAccessAdminMenu = (item: AdminMenuItem): boolean =>
  hasPermission(item.permission) && (!item.role || hasRole(item.role))
