import { useEffect, useState } from 'react'
import { fetchMergeRequestComments } from '../api/mergeRequests'
import type { MergeRequestComment } from '../types'
import { MergeRequestCommentDiff } from './MergeRequestCommentDiff'
import './MergeRequestComments.css'

interface MergeRequestCommentsProps {
  projectId: number
  mergeRequestId: number
  revision: number
}

const commentDateFormat = new Intl.DateTimeFormat('ru-RU', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

export function MergeRequestComments({ projectId, mergeRequestId, revision }: MergeRequestCommentsProps) {
  const [comments, setComments] = useState<MergeRequestComment[]>()
  const [hasError, setHasError] = useState(false)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const request = new AbortController()
    fetchMergeRequestComments(projectId, mergeRequestId, request.signal)
      .then((items) => {
        if (request.signal.aborted) return
        setComments(items)
        setHasError(false)
      })
      .catch(() => {
        if (!request.signal.aborted) setHasError(true)
      })
    return () => request.abort()
  }, [projectId, mergeRequestId, revision, attempt])

  return (
    <section className="comment-panel" aria-label={`Комментарии к MR !${mergeRequestId}`}>
      <header className="comment-panel-header">
        <h2>Комментарии</h2>
        {comments && <span className="comment-count">{comments.length}</span>}
      </header>

      {hasError && (
        <div className="comment-message" role="alert">
          <span>Не удалось загрузить комментарии.</span>
          <button type="button" className="secondary-button" onClick={() => {
            setHasError(false)
            setAttempt((previous) => previous + 1)
          }}>Повторить</button>
        </div>
      )}
      {!comments && !hasError && <p className="comment-message" role="status">Загрузка комментариев…</p>}
      {comments?.length === 0 && !hasError && <p className="comment-message">Комментариев пока нет.</p>}

      {comments && comments.length > 0 && (
        <ul className="comment-list">
          {groupComments(comments).map((thread) => (
            <li className="comment-thread" key={thread[0].noteId}>
              <CommentItem note={thread[0]} />
              {thread.length > 1 && (
                <ul className="comment-replies" aria-label="Ответы">
                  {thread.slice(1).map((note) => (
                    <li key={note.noteId}><CommentItem note={note} /></li>
                  ))}
                </ul>
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

function groupComments(comments: MergeRequestComment[]): MergeRequestComment[][] {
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

function CommentItem({ note }: { note: MergeRequestComment }) {
  const initials = note.authorName.trim().split(/\s+/).slice(0, 2)
    .map((part) => Array.from(part)[0]?.toLocaleUpperCase('ru-RU') ?? '').join()

  return (
    <article className="comment-item">
      <span className="comment-avatar" data-color={note.authorId % 4} aria-hidden="true">{initials || '?'}</span>
      <div className="comment-content">
        <div className="comment-author-line">
          <strong>{note.authorName}</strong>
          <time dateTime={note.createdAt}>{commentDateFormat.format(new Date(note.createdAt))}</time>
        </div>
        <MergeRequestCommentDiff note={note} />
        <p className="comment-body">{note.body}</p>
      </div>
    </article>
  )
}
