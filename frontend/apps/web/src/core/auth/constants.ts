/** 文档生命周期内固定认证范围；跨前后台导航重新加载，隔离请求与状态。 */
export type AuthScope = 'front' | 'admin'
export const authScopeForPath = (path: string): AuthScope =>
  /^\/admin(?:\/|$)/.test(path) ? 'admin' : 'front'
export const AUTH_SCOPE = authScopeForPath(typeof window === 'undefined' ? '/' : window.location.pathname)
export const AUTH_STORAGE_KEY = `kite_${AUTH_SCOPE}_auth_session`
export const TOKEN_STORAGE_KEY = `kite_${AUTH_SCOPE}_token`
export const UI_THEME_STORAGE_KEY = `kite_${AUTH_SCOPE}_ui_theme`
export const AUTH_CHANGE_EVENT = `kite-${AUTH_SCOPE}-auth-change`
