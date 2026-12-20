import type { MergeRequestComment } from '../types'
import './MergeRequestCommentDiff.css'

interface DiffLine {
  oldLine: number | null
  newLine: number | null
  text: string
  kind: 'added' | 'removed' | 'context'
}

interface DiffHunk {
  header: string
  lines: DiffLine[]
}

export function MergeRequestCommentDiff({ note }: { note: MergeRequestComment }) {
  const { filePath, oldLine, newLine, diff } = note
  if (!filePath && oldLine == null && newLine == null && !diff) return null

  const hasPosition = oldLine != null || newLine != null
  const matchesPosition = (line: DiffLine) => hasPosition
    && (oldLine == null || line.oldLine === oldLine)
    && (newLine == null || line.newLine === newLine)
  const hunks = diff ? parseHunks(diff) : []
  const hunk = hasPosition ? hunks.find((item) => item.lines.some(matchesPosition)) : hunks[0]

  return (
    <div className="comment-diff">
      <div className="comment-diff-heading">
        <span className="comment-diff-file">{filePath ?? 'Изменённый код'}</span>
        <span className="comment-diff-position">
          {oldLine != null && <span>−{oldLine}</span>}
          {newLine != null && <span>+{newLine}</span>}
        </span>
      </div>
      {hunk ? (
        <div className="comment-diff-scroll" tabIndex={0} aria-label="Фрагмент изменений">
          <div className="comment-diff-hunk">{hunk.header}</div>
          <div className="comment-diff-lines">
            {hunk.lines.map((line, index) => (
              <div
                key={index}
                className={`comment-diff-line ${line.kind}${matchesPosition(line) ? ' comment-diff-target' : ''}`}
                aria-label={matchesPosition(line) ? 'Строка комментария' : undefined}
              >
                <span className="comment-diff-number">{line.oldLine ?? ''}</span>
                <span className="comment-diff-number">{line.newLine ?? ''}</span>
                <code>{line.text}</code>
              </div>
            ))}
          </div>
        </div>
      ) : diff && !hasPosition ? (
        <pre className="comment-diff-raw">{diff}</pre>
      ) : (
        <p className="comment-diff-unavailable">Текст изменений для этой строки недоступен.</p>
      )}
    </div>
  )
}

function parseHunks(diff: string): DiffHunk[] {
  const hunks: DiffHunk[] = []
  let current: DiffHunk | undefined
  let oldLine = 0
  let newLine = 0

  for (const text of diff.split(/\r?\n/)) {
    const header = /^@@ -(\d+)(?:,\d+)? \+(\d+)(?:,\d+)? @@/.exec(text)
    if (header) {
      oldLine = Number(header[1])
      newLine = Number(header[2])
      current = { header: text, lines: [] }
      hunks.push(current)
    } else if (current && text.startsWith('+')) {
      current.lines.push({ oldLine: null, newLine: newLine++, text, kind: 'added' })
    } else if (current && text.startsWith('-')) {
      current.lines.push({ oldLine: oldLine++, newLine: null, text, kind: 'removed' })
    } else if (current && text.startsWith(' ')) {
      current.lines.push({ oldLine: oldLine++, newLine: newLine++, text, kind: 'context' })
    }
  }

  return hunks
}
