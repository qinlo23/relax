import { createApp } from 'vue'
import App from './App.vue'
import { setupAppPlugins } from '@/core/plugins'
import { initializeUiTheme } from '@kite/ui/theme'
import { UI_THEME_STORAGE_KEY } from '@kite/platform/constants'

initializeUiTheme({ storageKey: UI_THEME_STORAGE_KEY })
const app = createApp(App)

setupAppPlugins(app)
app.mount('#app')
