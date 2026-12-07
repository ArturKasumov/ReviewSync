import { useEffect, useState } from 'react'
import { fetchMergeRequests } from '../api/mergeRequests'
import type { MergeRequestPage, MergeRequestState } from '../types'

const PAGE_SIZE = 25

export function useMergeRequestPage(state: MergeRequestState, revision: number) {
  const [page, setPage] = useState(0)
  const [response, setResponse] = useState<MergeRequestPage>()
  const [hasError, setHasError] = useState(false)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const request = new AbortController()
    fetchMergeRequests(state, page, PAGE_SIZE, request.signal)
      .then((next) => {
        if (request.signal.aborted) return
        if (page > 0 && next.mergeRequests.length === 0) {
          setResponse(undefined)
          setPage(0)
        } else {
          setResponse(next)
        }
        setHasError(false)
      })
      .catch(() => {
        if (!request.signal.aborted) setHasError(true)
      })
    return () => request.abort()
  }, [state, page, revision, attempt])

  function changePage(nextPage: number) {
    setResponse(undefined)
    setPage(nextPage)
  }

  function retry() {
    setHasError(false)
    setAttempt((previous) => previous + 1)
  }

  return { page, response, hasError, changePage, retry }
}
