import type { MergeRequestComment } from '@/entities/merge-request'

export function groupComments(comments: MergeRequestComment[]): MergeRequestComment[][] {
  const discussions = new Map<string, MergeRequestComment[]>()
  const threads: MergeRequestComment[][] = []

  for (const comment of comments) {
    const existing = comment.discussionId ? discussions.get(comment.discussionId) : undefined
    if (existing) {
      existing.push(comment)
    } else {
      const thread = [comment]
      threads.push(thread)
      if (comment.discussionId) discussions.set(comment.discussionId, thread)
    }
  }

  return threads
}
