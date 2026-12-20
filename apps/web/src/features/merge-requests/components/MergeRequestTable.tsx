import { useState } from 'react'
import type { MergeRequestItem } from '../types'
import { MergeRequestComments } from './MergeRequestComments'
import './MergeRequestTable.css'

interface MergeRequestTableProps {
  items: MergeRequestItem[]
  revision: number
}

export function MergeRequestTable({ items, revision }: MergeRequestTableProps) {
  return (
    <div className="merge-requests-scroll">
      <table className="merge-requests">
        <thead>
          <tr>
            <th scope="col">Номер</th>
            <th scope="col">Автор</th>
            <th scope="col">Заголовок</th>
            <th scope="col">Ссылка</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <MergeRequestRow key={`${item.projectId}:${item.mergeRequestId}`} item={item} revision={revision} />
          ))}
        </tbody>
      </table>
    </div>
  )
}

function MergeRequestRow({ item, revision }: { item: MergeRequestItem; revision: number }) {
  const [expanded, setExpanded] = useState(false)
  const commentsId = `comments-${item.projectId}-${item.mergeRequestId}`

  return (
    <>
      <tr className={expanded ? 'merge-request-row-expanded' : undefined}>
        <td><span className="merge-request-number">!{item.mergeRequestId}</span></td>
        <td>
          <div className="merge-request-author">
            {item.authorAvatarUrl && (
              <img
                key={item.authorAvatarUrl}
                className="merge-request-avatar"
                src={item.authorAvatarUrl}
                alt=""
                width={24}
                height={24}
                loading="lazy"
                referrerPolicy="no-referrer"
                onError={(event) => { event.currentTarget.hidden = true }}
              />
            )}
            <span>{item.authorName ?? 'Не указан'}</span>
          </div>
        </td>
        <td className="merge-request-title">
          {item.title}
          <div className="merge-request-meta">
            <small className="merge-request-project">Проект {item.projectId}</small>
            <button
              type="button"
              className="comment-toggle"
              aria-expanded={expanded}
              aria-controls={expanded ? commentsId : undefined}
              aria-label={`Комментарии к MR !${item.mergeRequestId}, проект ${item.projectId}`}
              onClick={() => setExpanded((previous) => !previous)}
            >
              <span className="comment-toggle-icon" aria-hidden="true" />
              Комментарии
              <span className="comment-toggle-chevron" aria-hidden="true" />
            </button>
          </div>
        </td>
        <td>
          <a href={item.url} target="_blank" rel="noopener noreferrer"
            aria-label={`Запрос !${item.mergeRequestId}, проект ${item.projectId}, GitLab, новая вкладка`}>
            GitLab <span aria-hidden="true">↗</span>
          </a>
        </td>
      </tr>
      {expanded && (
        <tr className="merge-request-comments-row" id={commentsId}>
          <td colSpan={4}>
            <MergeRequestComments
              projectId={item.projectId}
              mergeRequestId={item.mergeRequestId}
              revision={revision}
            />
          </td>
        </tr>
      )}
    </>
  )
}
