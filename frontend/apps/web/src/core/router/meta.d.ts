import 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    role?: string
    showFooter?: boolean
    contentMode?: 'standard' | 'fullscreen'
  }
}
