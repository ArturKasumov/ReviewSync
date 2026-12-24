import { useEffect, useState } from 'react'
import { fetchGitLabUsers, type GitLabUser } from '@/entities/gitlab-user'

const STORAGE_KEY = 'reviewsync.userId'

export function useSelectedUser(revision: number) {
  const [users, setUsers] = useState<GitLabUser[]>()
  const [selectedUserId, setSelectedUserId] = useState(() => localStorage.getItem(STORAGE_KEY) ?? '')
  const [usersError, setUsersError] = useState(false)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const request = new AbortController()
    fetchGitLabUsers(request.signal)
      .then((next) => {
        if (request.signal.aborted) return
        setUsers(next)
        setUsersError(false)
      })
      .catch(() => {
        if (!request.signal.aborted) setUsersError(true)
      })
    return () => request.abort()
  }, [revision, attempt])

  const userId = users?.find((user) => String(user.id) === selectedUserId)?.id

  function selectUser(id: string) {
    setSelectedUserId(id)
    if (id) localStorage.setItem(STORAGE_KEY, id)
    else localStorage.removeItem(STORAGE_KEY)
  }

  return { users, userId, usersError, selectUser, retryUsers: () => setAttempt((previous) => previous + 1) }
}
