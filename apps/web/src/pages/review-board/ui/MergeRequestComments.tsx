import { useState } from 'react'
import { useTranslation } from 'react-i18next'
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

export function MergeRequestComments({ projectId, mergeRequestNumber, revision }: MergeRequestCommentsProps) {
  const { t } = useTranslation()
  const { comments, hasError, retry } = useMergeRequestComments(projectId, mergeRequestNumber, revision)

  return (
    <section className={styles['comment-panel']} aria-label={t('comments.label', { number: mergeRequestNumber })}>
      <header className={styles['comment-panel-header']}>
        <h2>{t('comments.heading')}</h2>
        {comments && <span className={styles['comment-count']}>{comments.length}</span>}
      </header>

      {hasError && (
        <div className={styles['comment-message']} role="alert">
          <span>{t('comments.error')}</span>
          <button type="button" className={buttonStyles['secondary-button']} onClick={retry}>{t('retry')}</button>
        </div>
      )}
      {!comments && !hasError && <p className={styles['comment-message']} role="status">{t('comments.loading')}</p>}
      {comments?.length === 0 && !hasError && <p className={styles['comment-message']}>{t('comments.empty')}</p>}

      {comments && comments.length > 0 && (
        <ul className={styles['comment-list']}>
          {groupComments(comments).map((thread) => (
            <li className={styles['comment-thread']} key={thread[0].noteId}>
              <CommentItem note={thread[0]} />
              {thread.length > 1 && (
                <ul className={styles['comment-replies']} aria-label={t('comments.replies')}>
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
  const { i18n } = useTranslation()
  const [failedAvatarUrl, setFailedAvatarUrl] = useState<string | null>(null)
  const locale = i18n.resolvedLanguage ?? 'en'
  const commentDateFormat = new Intl.DateTimeFormat(locale, {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
  const initials = note.authorName.trim().split(/\s+/).slice(0, 2)
    .map((part) => Array.from(part)[0]?.toLocaleUpperCase(locale) ?? '').join()

  return (
    <article className={styles['comment-item']}>
      {note.authorAvatarUrl && note.authorAvatarUrl !== failedAvatarUrl ?
          <img className={styles['comment-avatar']} src={note.authorAvatarUrl} alt="" loading="lazy"
               referrerPolicy="no-referrer" onError={() => setFailedAvatarUrl(note.authorAvatarUrl ?? null)}/> :
          <span className={styles['comment-avatar']} data-color={note.authorId % 4}
                aria-hidden="true">{initials || '?'}</span>}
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
