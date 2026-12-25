import { useTranslation } from 'react-i18next'
import { LanguageSwitcher } from './LanguageSwitcher'
import { ThemeSwitcher } from './ThemeSwitcher'
import styles from './AppHeader.module.css'

interface AppHeaderProps {
  connection?: 'connecting' | 'connected' | 'reconnecting'
  onLogout?: () => void
  loggingOut?: boolean
  logoutError?: boolean
}

export function AppHeader({ connection, onLogout, loggingOut, logoutError }: AppHeaderProps) {
  const { t } = useTranslation()

  return (
    <header className={styles['topbar']}>
      <div className={`${styles['topbar-inner']} page-width`}>
        <div className={styles['brand']}>
          <svg className={styles['brand-mark']} viewBox="0 0 96 48" aria-hidden="true">
            <path
              d="M14 24h4c15 0 12-18 29-18 15 0 16 18 37 18M18 24c15 0 12 18 29 18 15 0 16-18 37-18"
              fill="none" stroke="currentColor" strokeWidth="4" strokeLinecap="round"
            />
            <circle cx="8" cy="24" r="5.5" fill="none" stroke="currentColor" strokeWidth="3.5" />
            <circle cx="47" cy="6" r="6" fill="currentColor" />
            <circle cx="47" cy="42" r="6" fill="currentColor" />
            <circle className={styles['brand-check']} cx="84" cy="24" r="12" />
            <path d="m78.5 24 3.7 3.7 7.4-7.4" fill="none" stroke="var(--brand-check-ink)"
              strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" />
          </svg>
          <span>ReviewSync</span>
        </div>
        <div className={styles['header-actions']}>
          {connection === 'reconnecting' && (
            <div className={styles['connection-warning']} role="alert">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
                strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M10.3 3.9 2.7 17a2 2 0 0 0 1.7 3h15.2a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z" />
                <path d="M12 9v4m0 3h.01" />
              </svg>
              {t('connection.reconnecting')}
            </div>
          )}
          <ThemeSwitcher />
          <LanguageSwitcher />
          {onLogout && (
            <button className={styles.logout} type="button" onClick={onLogout} disabled={loggingOut}
              aria-busy={loggingOut}>
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
                strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4m7 14 5-5-5-5m5 5H9" />
              </svg>
              {t('auth.signOut')}
            </button>
          )}
          {logoutError && <span className={styles['logout-error']} role="alert">{t('auth.logoutError')}</span>}
        </div>
      </div>
    </header>
  )
}
