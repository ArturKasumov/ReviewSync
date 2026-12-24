export const themes = ['system', 'light', 'dark'] as const

export type Theme = (typeof themes)[number]

export const themeStorageKey = 'review-sync-theme'

export function getSavedTheme(): Theme {
  try {
    const savedTheme = localStorage.getItem(themeStorageKey)
    if (savedTheme === 'light' || savedTheme === 'dark') return savedTheme
  } catch {
    // Use the system theme when storage is unavailable.
  }
  return 'system'
}

export function applyTheme(theme: Theme) {
  document.documentElement.dataset.theme = theme
}

export function changeTheme(theme: Theme) {
  applyTheme(theme)
  try {
    localStorage.setItem(themeStorageKey, theme)
  } catch {
    // Theme switching remains available when storage is blocked.
  }
}
