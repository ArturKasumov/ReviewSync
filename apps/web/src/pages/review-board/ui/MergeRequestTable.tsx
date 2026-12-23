import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import type { MergeRequestItem } from '@/entities/merge-request'
import { MergeRequestComments } from './MergeRequestComments'
import styles from './MergeRequestTable.module.css'

function ReviewBadge({ state, hasComments }: { state?: string; hasComments?: boolean }) {
  const { t } = useTranslation()
  const showComments = hasComments && (!state || ['unreviewed', 'review_started', 'reviewed'].includes(state))
  const status = showComments ? 'commented' : state

  return (
    <span className={styles.badge} data-state={status}>
      {t(`table.reviewStates.${status ?? ''}`, { defaultValue: t('table.unknownStatus') })}
    </span>
  )
}

interface MergeRequestTableProps {
  items: MergeRequestItem[]
  revision: number
}

export function MergeRequestTable({ items, revision }: MergeRequestTableProps) {
  const { t } = useTranslation()

  return (
    <div className={styles['merge-requests-scroll']}>
      <table className={styles['merge-requests']}>
        <thead>
          <tr>
            <th scope="col">{t('table.mergeRequest')}</th>
            <th scope="col">{t('table.reviewers')}</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <MergeRequestRow key={item.id} item={item} revision={revision} />
          ))}
        </tbody>
      </table>
    </div>
  )
}

function MergeRequestRow({ item, revision }: { item: MergeRequestItem; revision: number }) {
  const { t } = useTranslation()
  const [expanded, setExpanded] = useState(false)
  const projectName = item.projectName?.trim()
  const projectLabel = projectName || t('table.project', { projectId: item.projectId })
  const commentsId = `comments-${item.id}`

  return (
    <>
      <tr className={expanded ? styles['merge-request-row-expanded'] : undefined}>
        <td>
          <div className={styles.identity}>
            <span className={styles['merge-request-number']}>!{item.mergeRequestNumber}</span>
            {projectName && <span>{projectName}</span>}
          </div>
          <h3 className={styles['merge-request-title']}>{item.title}</h3>
          <div className={styles['merge-request-meta']}>
            <UserProfile name={item.authorName} avatarUrl={item.authorAvatarUrl} />
            <div className={styles.actions}>
              <button
                type="button"
                className={styles['comment-toggle']}
                aria-expanded={expanded}
                aria-controls={expanded ? commentsId : undefined}
                aria-label={t('table.commentsLabel', { number: item.mergeRequestNumber, projectLabel })}
                onClick={() => setExpanded((previous) => !previous)}
              >
                <span className={styles['comment-toggle-icon']} aria-hidden="true" />
                {t('comments.heading')}
                <span className={styles['comment-toggle-chevron']} aria-hidden="true" />
              </button>
              <a href={item.url} target="_blank" rel="noopener noreferrer"
                aria-label={t('table.gitLabLink', { number: item.mergeRequestNumber, projectLabel })}>
                GitLab <span aria-hidden="true">↗</span>
              </a>
            </div>
          </div>
        </td>
        <td>
          <div className={styles.reviewers}>
            <span className={styles.mobileLabel}>{t('table.reviewers')}</span>
            {item.reviewers?.length ? (
              <ul className={styles.reviewerList}>
                {item.reviewers.map((reviewer) => (
                  <li className={styles.reviewer} key={reviewer.id}>
                    <UserProfile name={reviewer.name} avatarUrl={reviewer.avatarUrl} />
                    <ReviewBadge state={reviewer.state} hasComments={reviewer.hasComments} />
                  </li>
                ))}
              </ul>
            ) : t('table.unassigned')}
          </div>
        </td>
      </tr>
      {expanded && (
        <tr className={styles['merge-request-comments-row']} id={commentsId}>
          <td colSpan={2}>
            <MergeRequestComments
              projectId={item.projectId}
              mergeRequestNumber={item.mergeRequestNumber}
              revision={revision}
            />
          </td>
        </tr>
      )}
    </>
  )
}

function UserProfile({ name, avatarUrl }: { name?: string | null; avatarUrl?: string | null }) {
  const { t } = useTranslation()

  return (
    <div className={styles['merge-request-author']}>
      {avatarUrl && (
        <img
          key={avatarUrl}
          className={styles['merge-request-avatar']}
          src={avatarUrl}
          alt=""
          width={24}
          height={24}
          loading="lazy"
          referrerPolicy="no-referrer"
          onError={(event) => { event.currentTarget.hidden = true }}
        />
      )}
      <span>{name ?? t('table.unknownAuthor')}</span>
    </div>
  )
}
