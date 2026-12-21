import { useState, type KeyboardEvent } from 'react'
import type { MergeRequestState } from '@/entities/merge-request'
import { MergeRequestList } from './MergeRequestList'
import styles from './MergeRequestBoard.module.css'

const tabs = [
  { state: 'OPEN', label: 'Открытые' },
  { state: 'CLOSE', label: 'Закрытые' },
] as const

interface MergeRequestBoardProps {
  revision: number
}

export function MergeRequestBoard({ revision }: MergeRequestBoardProps) {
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
      <h1 id="board-heading">Доска ревью</h1>
      <div className={styles['board-card']}>
        <div className={styles['tabs']} role="tablist" aria-label="Статус запроса">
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
              {tab.label}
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
  if (key === 'Home') return 'OPEN'
  if (key === 'End') return 'CLOSE'
  return active === 'OPEN' ? 'CLOSE' : 'OPEN'
}
