import type { MergeRequestItem } from '../types'
import './MergeRequestTable.css'

interface MergeRequestTableProps {
  items: MergeRequestItem[]
}

export function MergeRequestTable({ items }: MergeRequestTableProps) {
  return (
    <table className="merge-requests">
      <thead>
        <tr>
          <th scope="col">Номер</th>
          <th scope="col">Заголовок</th>
          <th scope="col">Ссылка</th>
        </tr>
      </thead>
      <tbody>
        {items.map((item) => (
          <tr key={`${item.projectId}:${item.mergeRequestId}`}>
            <td><span className="merge-request-number">!{item.mergeRequestId}</span></td>
            <td className="merge-request-title">
              {item.title}
              <small className="merge-request-project">Проект {item.projectId}</small>
              <small className="merge-request-author">
                {item.authorAvatarUrl && (
                  <img
                    key={item.authorAvatarUrl}
                    className="merge-request-avatar"
                    src={item.authorAvatarUrl}
                    alt=""
                    width={20}
                    height={20}
                    loading="lazy"
                    referrerPolicy="no-referrer"
                    onError={(event) => { event.currentTarget.hidden = true }}
                  />
                )}
                <span>Автор: {item.authorName ?? 'не указан'}</span>
              </small>
            </td>
            <td>
              <a href={item.url} target="_blank" rel="noopener noreferrer"
                aria-label={`Запрос !${item.mergeRequestId}, проект ${item.projectId}, GitLab, новая вкладка`}>
                GitLab <span aria-hidden="true">↗</span>
              </a>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
