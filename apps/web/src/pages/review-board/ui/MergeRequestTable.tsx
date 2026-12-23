import { useState } from 'react'
import type { MergeRequestItem } from '@/entities/merge-request'
import { MergeRequestComments } from './MergeRequestComments'
import styles from './MergeRequestTable.module.css'

const reviewStates = new Map([
  ['commented', 'Оставил комментарии'],
  ['approved', 'Одобрил'],
  ['review_started', 'Смотрит'],
  ['requested_changes', 'Запросил изменения'],
  ['unreviewed', 'Не начал'],
  ['reviewed', 'Завершил ревью'],
  ['unapproved', 'Отозвал одобрение'],
  ['review_failed', 'Ошибка ревью'],
])

function ReviewBadge({ state, hasComments }: { state?: string; hasComments?: boolean }) {
  const showComments = hasComments && (!state || ['unreviewed', 'review_started', 'reviewed'].includes(state))
  const status = showComments ? 'commented' : state

  return (
    <span className={styles.badge} data-state={status}>
      {reviewStates.get(status ?? '') ?? 'Статус неизвестен'}
    </span>
  )
}

interface MergeRequestTableProps {
  items: MergeRequestItem[]
  revision: number
}

export function MergeRequestTable({ items, revision }: MergeRequestTableProps) {
  return (
    <div className={styles['merge-requests-scroll']}>
      <table className={styles['merge-requests']}>
        <thead>
          <tr>
            <th scope="col">Мерж-реквест</th>
            <th scope="col">Ревьюеры</th>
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
  const [expanded, setExpanded] = useState(false)
  const projectName = item.projectName?.trim()
  const projectLabel = projectName || `проект ${item.projectId}`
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
                aria-label={`Комментарии к MR !${item.mergeRequestNumber}, ${projectLabel}`}
                onClick={() => setExpanded((previous) => !previous)}
              >
                <span className={styles['comment-toggle-icon']} aria-hidden="true" />
                Комментарии
                <span className={styles['comment-toggle-chevron']} aria-hidden="true" />
              </button>
              <a href={item.url} target="_blank" rel="noopener noreferrer"
                aria-label={`Запрос !${item.mergeRequestNumber}, ${projectLabel}, GitLab, новая вкладка`}>
                GitLab <span aria-hidden="true">↗</span>
              </a>
            </div>
          </div>
        </td>
        <td>
          <div className={styles.reviewers}>
            <span className={styles.mobileLabel}>Ревьюеры</span>
            {item.reviewers?.length ? (
              <ul className={styles.reviewerList}>
                {item.reviewers.map((reviewer) => (
                  <li className={styles.reviewer} key={reviewer.id}>
                    <UserProfile name={reviewer.name} avatarUrl={reviewer.avatarUrl} />
                    <ReviewBadge state={reviewer.state} hasComments={reviewer.hasComments} />
                  </li>
                ))}
              </ul>
            ) : 'Не назначены'}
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
      <span>{name ?? 'Не указан'}</span>
    </div>
  )
}
