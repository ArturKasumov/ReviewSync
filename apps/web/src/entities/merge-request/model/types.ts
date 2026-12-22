export type MergeRequestState = 'OPEN' | 'CLOSE' | 'MERGE'

export interface MergeRequestItem {
  id: number
  projectId: number
  mergeRequestNumber: number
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

export interface MergeRequestComment {
  noteId: number
  discussionId: string | null
  authorId: number
  authorName: string
  body: string
  createdAt: string
  filePath?: string | null
  oldLine?: number | null
  newLine?: number | null
  diff?: string | null
}
