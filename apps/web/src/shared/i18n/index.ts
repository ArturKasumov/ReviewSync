import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import en from './locales/en.json'
import uk from './locales/uk.json'
import ru from './locales/ru.json'
import { getSavedLanguage, isSupportedLanguage, languages, resolveLanguage, saveLanguage } from './language'

i18n.on('languageChanged', (language) => {
  document.documentElement.lang = language
})

void i18n.use(initReactI18next).init({
  resources: { en: { translation: en }, uk: { translation: uk }, ru: { translation: ru } },
  lng: resolveLanguage(getSavedLanguage(), [...navigator.languages, navigator.language]),
  supportedLngs: Object.keys(languages),
  fallbackLng: 'en',
  initAsync: false,
  interpolation: { escapeValue: false },
})

export function changeLanguage(language: string) {
  if (!isSupportedLanguage(language)) return

  void i18n.changeLanguage(language)
  saveLanguage(language)
}
