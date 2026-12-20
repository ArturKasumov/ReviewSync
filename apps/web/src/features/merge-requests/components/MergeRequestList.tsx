import { useMergeRequestPage } from '../hooks/useMergeRequestPage'
import type { MergeRequestState } from '../types'
import { MergeRequestTable } from './MergeRequestTable'
import './MergeRequestList.css'

interface MergeRequestListProps {
  state: MergeRequestState
  revision: number
}

export function MergeRequestList({ state, revision }: MergeRequestListProps) {
  const { page, response, hasError, changePage, retry } = useMergeRequestPage(state, revision)

  if (hasError) {
    return (
      <div className="list-message">
        <p role="alert">Не удалось загрузить запросы.</p>
        <button type="button" className="secondary-button" onClick={retry}>Повторить</button>
      </div>
    )
  }

  if (!response) {
    return <p className="list-message" role="status">Загрузка запросов…</p>
  }

  if (response.mergeRequests.length === 0) {
    return (
      <p className="list-message" role="status">
        {state === 'OPEN' ? 'Открытых запросов пока нет' : 'Закрытых запросов пока нет'}
      </p>
    )
  }

  return (
    <>
      <MergeRequestTable items={response.mergeRequests} revision={revision} />

      {(page > 0 || response.hasNextPage) && (
        <nav className="pagination" aria-label="Страницы запросов">
          <button type="button" className="secondary-button" disabled={page === 0}
            onClick={() => changePage(page - 1)}>Назад</button>
          <span>Страница {page + 1}</span>
          <button type="button" className="secondary-button" disabled={!response.hasNextPage}
            onClick={() => changePage(page + 1)}>Далее</button>
        </nav>
      )}
    </>
  )
}
