import { useEffect, useRef, useState, type KeyboardEvent } from 'react'
import { useTranslation } from 'react-i18next'
import styles from './PersonalQueueFilter.module.css'

const filters = [
  { value: 'ALL' },
  { value: 'REVIEW' },
  { value: 'MINE' },
] as const

export type BoardFilter = (typeof filters)[number]['value']

interface PersonalQueueFilterProps {
  value: BoardFilter
  hasUser: boolean
  onChange: (value: BoardFilter) => void
}

export function PersonalQueueFilter({ value, hasUser, onChange }: PersonalQueueFilterProps) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const root = useRef<HTMLDivElement>(null)
  const trigger = useRef<HTMLButtonElement>(null)
  const menu = useRef<HTMLDivElement>(null)
  const initialFocus = useRef<'first' | 'last' | 'selected'>('selected')

  useEffect(() => {
    if (!open) return
    const options = menu.current?.querySelectorAll<HTMLButtonElement>('button:not(:disabled)')
    if (options?.length) {
      const option = initialFocus.current === 'first' ? options[0]
        : initialFocus.current === 'last' ? options[options.length - 1]
        : menu.current?.querySelector<HTMLButtonElement>('[aria-checked="true"]:not(:disabled)') ?? options[0]
      option.focus()
    }

    function closeOutside(event: PointerEvent) {
      if (event.target instanceof Node && !root.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('pointerdown', closeOutside)
    return () => document.removeEventListener('pointerdown', closeOutside)
  }, [open])

  function closeAndFocus() {
    setOpen(false)
    trigger.current?.focus()
  }

  function handleMenuKeyDown(event: KeyboardEvent<HTMLDivElement>) {
    if (event.key === 'Escape') {
      event.preventDefault()
      closeAndFocus()
      return
    }
    if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) return
    event.preventDefault()
    const options = Array.from(menu.current?.querySelectorAll<HTMLButtonElement>('button:not(:disabled)') ?? [])
    const index = options.findIndex((option) => option === document.activeElement)
    const next = event.key === 'Home' ? 0 : event.key === 'End' ? options.length - 1
      : (index + (event.key === 'ArrowDown' ? 1 : -1) + options.length) % options.length
    options[next]?.focus()
  }

  return (
    <div className={styles.filter} ref={root}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false)
      }}>
      <button ref={trigger} type="button" className={styles.trigger}
        aria-label={t('board.filters.selected', { label: t(`board.filters.${value}`) })}
        aria-haspopup="menu" aria-expanded={open} aria-controls={open ? 'personal-queue-menu' : undefined}
        onClick={() => { initialFocus.current = 'selected'; setOpen(!open) }}
        onKeyDown={(event) => {
          if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
            event.preventDefault()
            initialFocus.current = event.key === 'ArrowDown' ? 'first' : 'last'
            setOpen(true)
          }
        }}>
        <svg viewBox="0 0 16 16" fill="none" aria-hidden="true">
          <path d="M2 4h12M4 8h8m-6 4h4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
        <span>{t(`board.filters.${value}`)}</span>
        <svg className={styles.chevron} viewBox="0 0 16 16" fill="none" aria-hidden="true">
          <path d="m4 6 4 4 4-4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </button>
      {open && (
        <div ref={menu} id="personal-queue-menu" className={styles.menu} role="menu" aria-label={t('board.filters.label')}
          onKeyDown={handleMenuKeyDown}>
          {filters.map((item) => (
            <button key={item.value} type="button" role="menuitemradio" aria-checked={value === item.value}
              tabIndex={-1} disabled={item.value !== 'ALL' && !hasUser}
              onClick={() => { onChange(item.value); closeAndFocus() }}>
              <span>{t(`board.filters.${item.value}`)}</span>
              {value === item.value && (
                <svg viewBox="0 0 16 16" fill="none" aria-hidden="true">
                  <path d="m3.5 8 3 3 6-6" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
                </svg>
              )}
            </button>
          ))}
          {!hasUser && <p>{t('board.filters.chooseUser')}</p>}
        </div>
      )}
    </div>
  )
}
