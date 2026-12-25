import { useEffect, useState } from 'react'

type ConnectionStatus = 'connecting' | 'connected' | 'reconnecting'

export function useMergeRequestEvents(onSessionCheck: () => void) {
  const [connection, setConnection] = useState<ConnectionStatus>('connecting')
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    const source = new EventSource('/api/v1/events')
    const refresh = () => setRevision((previous) => previous + 1)

    source.addEventListener('ready', () => {
      setConnection('connected')
      refresh()
    })
    source.addEventListener('merge_request_status_changed', refresh)
    source.addEventListener('merge_request_comments_changed', refresh)
    source.onerror = () => {
      setConnection('reconnecting')
      onSessionCheck()
    }

    return () => source.close()
  }, [onSessionCheck])

  return { connection, revision }
}
