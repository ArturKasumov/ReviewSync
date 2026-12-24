import { useTranslation } from 'react-i18next'
import { LanguageSwitcher } from './LanguageSwitcher'
import { ThemeSwitcher } from './ThemeSwitcher'
import type { GitLabUser } from '@/entities/gitlab-user'
import styles from './AppHeader.module.css'

interface AppHeaderProps {
  connection: 'connecting' | 'connected' | 'reconnecting'
  users?: GitLabUser[]
  userId?: number
  usersError: boolean
  onSelectUser: (id: string) => void
  onRetryUsers: () => void
}

export function AppHeader({ connection, users, userId, usersError, onSelectUser, onRetryUsers }: AppHeaderProps) {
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
        <div className={styles.profile}>
          <label htmlFor="selected-user">{t('profile.label')}</label>
          <select id="selected-user" value={userId ?? ''} disabled={!users?.length}
            onChange={(event) => onSelectUser(event.target.value)}>
            <option value="">{users ? t('profile.choose') : t('profile.loading')}</option>
            {users?.map((user) => (
              <option key={user.id} value={user.id}>{user.name} (#{user.id})</option>
            ))}
          </select>
          {users?.length === 0 && <span>{t('profile.empty')}</span>}
          {usersError && <button type="button" onClick={onRetryUsers}>{t('profile.retry')}</button>}
        </div>
        <div className={styles['header-actions']}>
          <div className={`${styles.connection} ${styles[`connection--${connection}`]}`} role="status">
            <span className={styles['connection-dot']} aria-hidden="true" />
            {t(`connection.${connection}`)}
          </div>
          <ThemeSwitcher />
          <LanguageSwitcher />
        </div>
      </div>
    </header>
  )
}
