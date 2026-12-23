import { useTranslation } from 'react-i18next'
import { parseHunks, type DiffLine } from '../lib/parseHunks'
import type { MergeRequestComment } from '@/entities/merge-request'
import styles from './MergeRequestCommentDiff.module.css'

export function MergeRequestCommentDiff({ note }: { note: MergeRequestComment }) {
  const { t } = useTranslation()
  const { filePath, oldLine, newLine, diff } = note
  if (!filePath && oldLine == null && newLine == null && !diff) return null

  const hasPosition = oldLine != null || newLine != null
  const matchesPosition = (line: DiffLine) => hasPosition
    && (oldLine == null || line.oldLine === oldLine)
    && (newLine == null || line.newLine === newLine)
  const hunks = diff ? parseHunks(diff) : []
  const hunk = hasPosition ? hunks.find((item) => item.lines.some(matchesPosition)) : hunks[0]

  return (
    <div className={styles['comment-diff']}>
      <div className={styles['comment-diff-heading']}>
        <span className={styles['comment-diff-file']}>{filePath ?? t('comments.changedCode')}</span>
        <span className={styles['comment-diff-position']}>
          {oldLine != null && <span>−{oldLine}</span>}
          {newLine != null && <span>+{newLine}</span>}
        </span>
      </div>
      {hunk ? (
        <div className={styles['comment-diff-scroll']} tabIndex={0} aria-label={t('comments.diff')}>
          <div className={styles['comment-diff-hunk']}>{hunk.header}</div>
          <div className={styles['comment-diff-lines']}>
            {hunk.lines.map((line, index) => (
              <div
                key={index}
                className={`${styles['comment-diff-line']} ${styles[line.kind]}${matchesPosition(line) ? ` ${styles['comment-diff-target']}` : ''}`}
                aria-label={matchesPosition(line) ? t('comments.commentLine') : undefined}
              >
                <span className={styles['comment-diff-number']}>{line.oldLine ?? ''}</span>
                <span className={styles['comment-diff-number']}>{line.newLine ?? ''}</span>
                <code>{line.text}</code>
              </div>
            ))}
          </div>
        </div>
      ) : diff && !hasPosition ? (
        <pre className={styles['comment-diff-raw']}>{diff}</pre>
      ) : (
        <p className={styles['comment-diff-unavailable']}>{t('comments.diffUnavailable')}</p>
      )}
    </div>
  )
}
