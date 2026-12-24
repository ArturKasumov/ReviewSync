import { useState, type KeyboardEvent } from 'react'
import { useTranslation } from 'react-i18next'
import type { MergeRequestState } from '@/entities/merge-request'
import { MergeRequestList } from './MergeRequestList'
import { PersonalQueueFilter, type BoardFilter } from './PersonalQueueFilter'
import styles from './MergeRequestBoard.module.css'

const tabs = [
  { state: 'OPEN' },
  { state: 'CLOSE' },
  { state: 'MERGE' },
] as const

interface MergeRequestBoardProps {
  revision: number
  userId?: number
}

export function MergeRequestBoard({ revision, userId }: MergeRequestBoardProps) {
  const { t } = useTranslation()
  const [selectedState, setState] = useState<MergeRequestState>('OPEN')
  const [selectedFilter, setFilter] = useState<BoardFilter>('ALL')
  const filter = userId === undefined ? 'ALL' : selectedFilter
  const state = filter === 'REVIEW' ? 'OPEN' : selectedState
  const visibleTabs = filter === 'REVIEW' ? tabs.filter((tab) => tab.state === 'OPEN') : tabs
  const authorId = filter === 'MINE' ? userId : undefined
  const reviewerId = filter === 'REVIEW' ? userId : undefined

  function moveTabFocus(event: KeyboardEvent<HTMLButtonElement>, active: MergeRequestState) {
    if (filter === 'REVIEW') return
    if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return

    event.preventDefault()
    const nextState = tabDestination(event.key, active)
    setState(nextState)
    document.getElementById(`tab-${nextState}`)?.focus()
  }

  return (
    <main className={`${styles['board']} page-width`} aria-label={t('board.heading')}>
      <div className={styles['board-card']}>
        <div className={styles.toolbar}>
          <div className={styles['tabs']} role="tablist" aria-label={t('board.status')}>
            {visibleTabs.map((tab) => (
              <button
                key={tab.state}
                id={`tab-${tab.state}`}
                data-state={tab.state}
                type="button"
                role="tab"
                aria-controls={`panel-${tab.state}`}
                aria-selected={state === tab.state}
                tabIndex={state === tab.state ? 0 : -1}
                onClick={() => setState(tab.state)}
                onKeyDown={(event) => moveTabFocus(event, tab.state)}
              >
                <span className={styles['tab-status-icon']} aria-hidden="true" />
                {t(`board.tabs.${tab.state}`)}
              </button>
            ))}
          </div>
          <PersonalQueueFilter value={filter} hasUser={userId !== undefined} onChange={setFilter} />
        </div>

        {visibleTabs.map((tab) => (
          <section
            key={tab.state}
            id={`panel-${tab.state}`}
            role="tabpanel"
            aria-labelledby={`tab-${tab.state}`}
            tabIndex={0}
            hidden={state !== tab.state}
          >
            {state === tab.state && <MergeRequestList key={`${filter}-${authorId ?? reviewerId ?? 'all'}`} state={state} revision={revision}
              authorId={authorId} reviewerId={reviewerId} />}
          </section>
        ))}
      </div>
    </main>
  )
}

function tabDestination(key: string, active: MergeRequestState): MergeRequestState {
  if (key === 'Home') return tabs[0].state
  if (key === 'End') return tabs[tabs.length - 1].state

  const index = tabs.findIndex((tab) => tab.state === active)
  const offset = key === 'ArrowLeft' ? -1 : 1
  return tabs[(index + offset + tabs.length) % tabs.length].state
}
