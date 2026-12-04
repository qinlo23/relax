import { readonly, ref } from 'vue'
import { DEFAULT_UI_THEME_ID, isUiThemeId, UI_THEMES, type UiThemeId } from './registry'

let listening = false
let storageKey: string
const activeTheme = ref<UiThemeId>(DEFAULT_UI_THEME_ID)

function applyTheme(themeId: UiThemeId, persist: boolean) {
  activeTheme.value = themeId

  if (typeof document !== 'undefined') {
    document.documentElement.dataset.uiTheme = themeId
  }

  if (persist && typeof window !== 'undefined') {
    window.localStorage.setItem(storageKey, themeId)
  }
}

export function initializeUiTheme(options: { storageKey: string }) {
  storageKey = options.storageKey
  if (typeof window !== 'undefined' && !listening) {
    listening = true
    window.addEventListener('storage', event => {
      if (event.key === storageKey) {
        applyTheme(isUiThemeId(event.newValue) ? event.newValue : DEFAULT_UI_THEME_ID, false)
      }
    })
  }
  const savedTheme = typeof window === 'undefined' ? null : window.localStorage.getItem(storageKey)
  applyTheme(isUiThemeId(savedTheme) ? savedTheme : DEFAULT_UI_THEME_ID, false)
}

export function useUiTheme() {
  return {
    activeTheme: readonly(activeTheme),
    themes: UI_THEMES,
    setTheme: (themeId: UiThemeId) => applyTheme(themeId, true),
  }
}

export * from './registry'
export type * from './types'
