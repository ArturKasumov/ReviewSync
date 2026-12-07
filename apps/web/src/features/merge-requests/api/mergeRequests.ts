import type { MergeRequestPage, MergeRequestState } from '../types'

export async function fetchMergeRequests(state: MergeRequestState, page: number, size: number, signal: AbortSignal) {
  const query = new URLSearchParams({ status: state, page: String(page), size: String(size) })
  const response = await fetch(`/api/v1/merge-requests?${query}`, { cache: 'no-store', signal })
  if (!response.ok) {
    throw new Error(`GET /api/v1/merge-requests: ${response.status}`)
  }
  return (await response.json()) as MergeRequestPage
}
