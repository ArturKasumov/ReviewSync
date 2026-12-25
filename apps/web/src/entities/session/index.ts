export interface CurrentUser {
  id: number
  name: string
  username: string
  avatarUrl: string | null
  csrfToken: string
  csrfHeaderName: string
}

export async function fetchCurrentUser(signal?: AbortSignal): Promise<CurrentUser | null> {
  const response = await fetch('/api/v1/auth/me', { cache: 'no-store', signal })
  if (response.status === 401) return null
  if (!response.ok) throw new Error('Could not load the current user')
  return await response.json() as CurrentUser
}

export async function logout(user: CurrentUser): Promise<void> {
  const response = await fetch('/api/v1/auth/logout', {
    method: 'POST',
    headers: { [user.csrfHeaderName]: user.csrfToken },
  })
  if (!response.ok) {
    // A session that has already expired does not need to be invalidated.
    if (response.status === 401 || (response.status === 403 && await fetchCurrentUser() === null)) return
    throw new Error('Could not sign out')
  }
}
