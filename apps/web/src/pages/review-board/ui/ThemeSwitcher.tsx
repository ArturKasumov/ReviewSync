import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { changeTheme, getSavedTheme, themes, type Theme } from '@/shared/theme/theme'
import styles from './ThemeSwitcher.module.css'

function ThemeIcon({ theme }: { theme: Theme }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {theme === 'system' && (
        <>
          <rect x="3" y="4" width="18" height="13" rx="2" />
          <path d="M12 17v4M8 21h8" />
        </>
      )}
      {theme === 'light' && (
        <>
          <circle cx="12" cy="12" r="4" />
          <path d="M12 2v2m0 16v2M2 12h2m16 0h2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
        </>
      )}
      {theme === 'dark' && (
        <path d="M20.9 13.3A9 9 0 0 1 10.7 3.1a9 9 0 1 0 10.2 10.2Z" />
      )}
    </svg>
  )
}

export function ThemeSwitcher() {
  const { t } = useTranslation()
  const [theme, setTheme] = useState(getSavedTheme)

  function selectTheme(theme: Theme) {
    changeTheme(theme)
    setTheme(theme)
  }

  return (
    <div className={styles.switcher} role="radiogroup" aria-label={t('theme.label')}>
      {themes.map((option) => (
        <label key={option} className={styles.option} title={t(`theme.${option}`)}>
          <input type="radio" name="theme" value={option} checked={theme === option}
            aria-label={t(`theme.${option}`)} onChange={() => selectTheme(option)} />
          <span className={styles.icon}><ThemeIcon theme={option} /></span>
        </label>
      ))}
    </div>
  )
}
