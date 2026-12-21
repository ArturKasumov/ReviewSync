export interface DiffLine {
  oldLine: number | null
  newLine: number | null
  text: string
  kind: 'added' | 'removed' | 'context'
}

interface DiffHunk {
  header: string
  lines: DiffLine[]
}

export function parseHunks(diff: string): DiffHunk[] {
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
