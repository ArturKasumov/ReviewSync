export const languages = {
  en: 'English',
  uk: 'Українська',
  ru: 'Русский',
} as const

export type Language = keyof typeof languages

export const languageStorageKey = 'review-sync-language'

export function getSavedLanguage(): string | null {
  try {
    return localStorage.getItem(languageStorageKey)
  } catch {
    return null
  }
}

export function saveLanguage(language: Language) {
  try {
    localStorage.setItem(languageStorageKey, language)
  } catch {
    // Language switching remains available when storage is blocked.
  }
}

export function isSupportedLanguage(language: string | null): language is Language {
  return language !== null && Object.hasOwn(languages, language)
}

export function resolveLanguage(savedLanguage: string | null, browserLanguages: readonly string[]): Language {
  if (isSupportedLanguage(savedLanguage)) return savedLanguage

  for (const locale of browserLanguages) {
    const language = locale.toLowerCase().split('-')[0]
    if (isSupportedLanguage(language)) return language
  }

  return 'en'
}
