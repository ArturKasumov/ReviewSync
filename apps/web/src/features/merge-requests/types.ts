export type MergeRequestState = 'OPEN' | 'CLOSE'

export interface MergeRequestItem {
  projectId: number
  mergeRequestId: number
  title: string
  url: string
  authorName?: string | null
  authorAvatarUrl?: string | null
  status: MergeRequestState
}

export interface MergeRequestPage {
  mergeRequests: MergeRequestItem[]
  hasNextPage: boolean
}
