import { groupComments } from '../lib/groupComments'
import { useMergeRequestComments } from '../model/useMergeRequestComments'
import type { MergeRequestComment } from '@/entities/merge-request'
import { MergeRequestCommentDiff } from './MergeRequestCommentDiff'
import styles from './MergeRequestComments.module.css'
import buttonStyles from './SecondaryButton.module.css'

interface MergeRequestCommentsProps {
  projectId: number
  mergeRequestNumber: number
  revision: number
}

const commentDateFormat = new Intl.DateTimeFormat('ru-RU', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

export function MergeRequestComments({ projectId, mergeRequestNumber, revision }: MergeRequestCommentsProps) {
  const { comments, hasError, retry } = useMergeRequestComments(projectId, mergeRequestNumber, revision)

  return (
    <section className={styles['comment-panel']} aria-label={`Комментарии к MR !${mergeRequestNumber}`}>
      <header className={styles['comment-panel-header']}>
        <h2>Комментарии</h2>
        {comments && <span className={styles['comment-count']}>{comments.length}</span>}
      </header>

      {hasError && (
        <div className={styles['comment-message']} role="alert">
          <span>Не удалось загрузить комментарии.</span>
          <button type="button" className={buttonStyles['secondary-button']} onClick={retry}>Повторить</button>
        </div>
      )}
      {!comments && !hasError && <p className={styles['comment-message']} role="status">Загрузка комментариев…</p>}
      {comments?.length === 0 && !hasError && <p className={styles['comment-message']}>Комментариев пока нет.</p>}

      {comments && comments.length > 0 && (
        <ul className={styles['comment-list']}>
          {groupComments(comments).map((thread) => (
            <li className={styles['comment-thread']} key={thread[0].noteId}>
              <CommentItem note={thread[0]} />
              {thread.length > 1 && (
                <ul className={styles['comment-replies']} aria-label="Ответы">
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

function CommentItem({ note }: { note: MergeRequestComment }) {
  const initials = note.authorName.trim().split(/\s+/).slice(0, 2)
    .map((part) => Array.from(part)[0]?.toLocaleUpperCase('ru-RU') ?? '').join()

  return (
    <article className={styles['comment-item']}>
      <span className={styles['comment-avatar']} data-color={note.authorId % 4} aria-hidden="true">{initials || '?'}</span>
      <div className={styles['comment-content']}>
        <div className={styles['comment-author-line']}>
          <strong>{note.authorName}</strong>
          <time dateTime={note.createdAt}>{commentDateFormat.format(new Date(note.createdAt))}</time>
        </div>
        <MergeRequestCommentDiff note={note} />
        <p className={styles['comment-body']}>{note.body}</p>
      </div>
    </article>
  )
}
