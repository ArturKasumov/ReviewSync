export interface GitLabUser {
  id: number
  name: string
  avatarUrl: string | null
}

export async function fetchGitLabUsers(signal: AbortSignal): Promise<GitLabUser[]> {
  const response = await fetch('/api/v1/users', { cache: 'no-store', signal })
  if (!response.ok) {
    throw new Error(`GET /api/v1/users: ${response.status}`)
  }
  return response.json()
}
