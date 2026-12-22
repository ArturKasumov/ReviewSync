import { useEffect, useState } from 'react'
import { fetchMergeRequestComments, type MergeRequestComment } from '@/entities/merge-request'

export function useMergeRequestComments(projectId: number, mergeRequestNumber: number, revision: number) {
  const [comments, setComments] = useState<MergeRequestComment[]>()
  const [hasError, setHasError] = useState(false)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const request = new AbortController()
    fetchMergeRequestComments(projectId, mergeRequestNumber, request.signal)
      .then((items) => {
        if (request.signal.aborted) return
        setComments(items)
        setHasError(false)
      })
      .catch(() => {
        if (!request.signal.aborted) setHasError(true)
      })
    return () => request.abort()
  }, [projectId, mergeRequestNumber, revision, attempt])

  function retry() {
    setHasError(false)
    setAttempt((previous) => previous + 1)
  }

  return { comments, hasError, retry }
}
