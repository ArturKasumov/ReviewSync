import { useState, type KeyboardEvent } from 'react'
import { useTranslation } from 'react-i18next'
import type { MergeRequestState } from '@/entities/merge-request'
import { MergeRequestList } from './MergeRequestList'
import styles from './MergeRequestBoard.module.css'

const tabs = [
  { state: 'OPEN' },
  { state: 'CLOSE' },
  { state: 'MERGE' },
] as const

interface MergeRequestBoardProps {
  revision: number
}

export function MergeRequestBoard({ revision }: MergeRequestBoardProps) {
  const { t } = useTranslation()
  const [state, setState] = useState<MergeRequestState>('OPEN')

  function moveTabFocus(event: KeyboardEvent<HTMLButtonElement>, active: MergeRequestState) {
    if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return

    event.preventDefault()
    const nextState = tabDestination(event.key, active)
    setState(nextState)
    document.getElementById(`tab-${nextState}`)?.focus()
  }

  return (
    <main className={`${styles['board']} page-width`} aria-labelledby="board-heading">
      <h1 id="board-heading">{t('board.heading')}</h1>
      <div className={styles['board-card']}>
        <div className={styles['tabs']} role="tablist" aria-label={t('board.status')}>
          {tabs.map((tab) => (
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

        {tabs.map((tab) => (
          <section
            key={tab.state}
            id={`panel-${tab.state}`}
            role="tabpanel"
            aria-labelledby={`tab-${tab.state}`}
            tabIndex={0}
            hidden={state !== tab.state}
          >
            {state === tab.state && <MergeRequestList state={state} revision={revision} />}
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
