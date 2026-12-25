import { useCallback, useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { fetchCurrentUser, logout, type CurrentUser } from '@/entities/session'
import { AppHeader, ReviewBoardPage } from '@/pages/review-board'
import styles from './App.module.css'

export function App() {
  const { t } = useTranslation()
  const [user, setUser] = useState<CurrentUser | null | undefined>(undefined)
  const [error, setError] = useState(false)
  const [logoutError, setLogoutError] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  const checkSession = useCallback(async (signal?: AbortSignal) => {
    try {
      const current = await fetchCurrentUser(signal)
      if (!signal?.aborted) {
        setUser(current)
        setError(false)
      }
    } catch {
      if (!signal?.aborted) setError(true)
    }
  }, [])

  useEffect(() => {
    const request = new AbortController()
    void checkSession(request.signal)
    return () => request.abort()
  }, [checkSession])

  async function signOut() {
    if (!user) return
    setLoggingOut(true)
    setLogoutError(false)
    try {
      await logout(user)
      window.location.replace('/')
    } catch {
      setLogoutError(true)
      setLoggingOut(false)
    }
  }

  if (user) return (
    <ReviewBoardPage user={user} onLogout={signOut} loggingOut={loggingOut}
      logoutError={logoutError} onSessionCheck={checkSession} />
  )

  return (
    <div className={styles['auth-layout']}>
      <AppHeader />
      <main className={styles.screen}>
        <section className={styles.card}>
          <h1>{t('auth.title')}</h1>
          {error ? <>
            <p role="alert">{t('auth.error')}</p>
            <button onClick={() => void checkSession()}>{t('retry')}</button>
          </> : user === undefined ? <p role="status">{t('auth.loading')}</p> : <>
            {new URLSearchParams(window.location.search).has('loginError') &&
              <p role="alert">{t('auth.loginError')}</p>}
            <a href="/oauth2/authorization/gitlab">{t('auth.signIn')}</a>
          </>}
        </section>
      </main>
    </div>
  )
}
