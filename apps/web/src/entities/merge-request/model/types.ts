export type MergeRequestState = 'OPEN' | 'CLOSE' | 'MERGE'

export interface MergeRequestItem {
  id: number
  projectId: number
  projectName?: string | null
  mergeRequestNumber: number
  title: string
  url: string
  authorName?: string | null
  authorAvatarUrl?: string | null
  reviewers?: { id: number; name: string; avatarUrl: string | null; state?: string; hasComments?: boolean }[]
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
  authorAvatarUrl?: string | null
  body: string
  createdAt: string
  filePath?: string | null
  oldLine?: number | null
  newLine?: number | null
  diff?: string | null
}
