import type { MergeRequestComment, MergeRequestPage, MergeRequestState } from '../model/types'

export async function fetchMergeRequests(state: MergeRequestState, page: number, size: number, signal: AbortSignal) {
  const query = new URLSearchParams({ status: state, page: String(page), size: String(size) })
  const response = await fetch(`/api/v1/merge-requests?${query}`, { cache: 'no-store', signal })
  if (!response.ok) {
    throw new Error(`GET /api/v1/merge-requests: ${response.status}`)
  }
  return (await response.json()) as MergeRequestPage
}

export async function fetchMergeRequestComments(projectId: number, mergeRequestNumber: number, signal: AbortSignal) {
  const response = await fetch(`/api/v1/merge-requests/${projectId}/${mergeRequestNumber}/comments`, {
    cache: 'no-store',
    signal,
  })
  if (!response.ok) {
    throw new Error(`GET merge request comments: ${response.status}`)
  }
  return (await response.json()) as MergeRequestComment[]
}
