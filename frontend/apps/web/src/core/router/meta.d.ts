import 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    showFooter?: boolean
    contentMode?: 'standard' | 'fullscreen'
  }
}
