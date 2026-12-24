import { useTranslation } from 'react-i18next'
import { useMergeRequestPage } from '../model/useMergeRequestPage'
import type { MergeRequestState } from '@/entities/merge-request'
import { MergeRequestTable } from './MergeRequestTable'
import styles from './MergeRequestList.module.css'
import buttonStyles from './SecondaryButton.module.css'

interface MergeRequestListProps {
  state: MergeRequestState
  revision: number
  authorId?: number
  reviewerId?: number
}

export function MergeRequestList({ state, revision, authorId, reviewerId }: MergeRequestListProps) {
  const { t } = useTranslation()
  const { page, response, hasError, changePage, retry } = useMergeRequestPage(state, revision, authorId, reviewerId)

  if (hasError) {
    return (
      <div className={styles['list-message']}>
        <p role="alert">{t('list.error')}</p>
        <button type="button" className={buttonStyles['secondary-button']} onClick={retry}>{t('retry')}</button>
      </div>
    )
  }

  if (!response) {
    return <p className={styles['list-message']} role="status">{t('list.loading')}</p>
  }

  if (response.mergeRequests.length === 0) {
    return (
      <p className={styles['list-message']} role="status">
        {reviewerId !== undefined ? t('list.empty.REVIEW') : authorId !== undefined ? t('list.empty.MINE') : t(`list.empty.${state}`)}
      </p>
    )
  }

  return (
    <>
      <MergeRequestTable items={response.mergeRequests} revision={revision} />

      {(page > 0 || response.hasNextPage) && (
        <nav className={styles['pagination']} aria-label={t('pagination.label')}>
          <button type="button" className={buttonStyles['secondary-button']} disabled={page === 0}
            onClick={() => changePage(page - 1)}>{t('pagination.previous')}</button>
          <span>{t('pagination.page', { page: page + 1 })}</span>
          <button type="button" className={buttonStyles['secondary-button']} disabled={!response.hasNextPage}
            onClick={() => changePage(page + 1)}>{t('pagination.next')}</button>
        </nav>
      )}
    </>
  )
}
