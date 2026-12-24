import { useEffect, useRef, useState, type KeyboardEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { changeLanguage } from '@/shared/i18n'
import { isSupportedLanguage, languages } from '@/shared/i18n/language'
import styles from './LanguageSwitcher.module.css'

const languageCodes = { en: 'EN', uk: 'UA', ru: 'RU' }

export function LanguageSwitcher() {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'en'
  const selected = isSupportedLanguage(language) ? language : 'en'
  const [open, setOpen] = useState(false)
  const root = useRef<HTMLDivElement>(null)
  const trigger = useRef<HTMLButtonElement>(null)
  const menu = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return

    menu.current?.querySelector<HTMLButtonElement>('[aria-checked="true"]')?.focus()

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
    if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) return

    event.preventDefault()
    const options = Array.from(menu.current?.querySelectorAll<HTMLButtonElement>('button') ?? [])
    const index = options.findIndex((option) => option === document.activeElement)
    const next = event.key === 'Home' ? 0 : event.key === 'End' ? options.length - 1
      : (index + (event.key === 'ArrowDown' ? 1 : -1) + options.length) % options.length
    options[next]?.focus()
  }

  return (
    <div className={styles.switcher} ref={root}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false)
      }}
      onKeyDown={(event) => {
        if (open && event.key === 'Escape') {
          event.preventDefault()
          closeAndFocus()
        }
      }}>
      <button ref={trigger} type="button" className={styles.trigger}
        aria-label={`${t('language')}: ${languages[selected]}`}
        aria-haspopup="menu" aria-expanded={open}
        aria-controls={open ? 'language-menu' : undefined}
        onClick={() => setOpen(!open)}
        onKeyDown={(event) => {
          if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
            event.preventDefault()
            setOpen(true)
          }
        }}>
        <span>{languageCodes[selected]}</span>
        <span className={styles.chevron} aria-hidden="true" />
      </button>

      {open && (
        <div ref={menu} id="language-menu" className={styles.menu} role="menu"
          aria-label={t('language')} onKeyDown={handleMenuKeyDown}>
          {Object.entries(languages).map(([code, label]) => (
            <button key={code} type="button" className={styles.option} role="menuitemradio"
              aria-checked={selected === code} tabIndex={-1}
              onClick={() => { changeLanguage(code); closeAndFocus() }}>
              <span lang={code}>{label}</span>
              {selected === code && <span className={styles.check} aria-hidden="true" />}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
