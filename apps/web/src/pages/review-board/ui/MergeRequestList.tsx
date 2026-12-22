import { useMergeRequestPage } from '../model/useMergeRequestPage'
import type { MergeRequestState } from '@/entities/merge-request'
import { MergeRequestTable } from './MergeRequestTable'
import styles from './MergeRequestList.module.css'
import buttonStyles from './SecondaryButton.module.css'

const emptyMessages: Record<MergeRequestState, string> = {
  OPEN: 'Открытых запросов пока нет',
  CLOSE: 'Закрытых запросов пока нет',
  MERGE: 'Слитых запросов пока нет',
}

interface MergeRequestListProps {
  state: MergeRequestState
  revision: number
}

export function MergeRequestList({ state, revision }: MergeRequestListProps) {
  const { page, response, hasError, changePage, retry } = useMergeRequestPage(state, revision)

  if (hasError) {
    return (
      <div className={styles['list-message']}>
        <p role="alert">Не удалось загрузить запросы.</p>
        <button type="button" className={buttonStyles['secondary-button']} onClick={retry}>Повторить</button>
      </div>
    )
  }

  if (!response) {
    return <p className={styles['list-message']} role="status">Загрузка запросов…</p>
  }

  if (response.mergeRequests.length === 0) {
    return (
      <p className={styles['list-message']} role="status">
        {emptyMessages[state]}
      </p>
    )
  }

  return (
    <>
      <MergeRequestTable items={response.mergeRequests} revision={revision} />

      {(page > 0 || response.hasNextPage) && (
        <nav className={styles['pagination']} aria-label="Страницы запросов">
          <button type="button" className={buttonStyles['secondary-button']} disabled={page === 0}
            onClick={() => changePage(page - 1)}>Назад</button>
          <span>Страница {page + 1}</span>
          <button type="button" className={buttonStyles['secondary-button']} disabled={!response.hasNextPage}
            onClick={() => changePage(page + 1)}>Далее</button>
        </nav>
      )}
    </>
  )
}
