import { useTranslation } from 'react-i18next'
import { LanguageSwitcher } from './LanguageSwitcher'
import styles from './AppHeader.module.css'

interface AppHeaderProps {
  connection: 'connecting' | 'connected' | 'reconnecting'
}

export function AppHeader({ connection }: AppHeaderProps) {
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
            <path d="m78.5 24 3.7 3.7 7.4-7.4" fill="none" stroke="#061526"
              strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" />
          </svg>
          <span>ReviewSync</span>
        </div>
        <div className={styles['header-actions']}>
          <div className={`${styles.connection} ${styles[`connection--${connection}`]}`} role="status">
            <span className={styles['connection-dot']} aria-hidden="true" />
            {t(`connection.${connection}`)}
          </div>
          <LanguageSwitcher />
        </div>
      </div>
    </header>
  )
}
