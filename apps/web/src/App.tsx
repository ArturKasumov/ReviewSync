import { AppHeader } from './components/AppHeader'
import { MergeRequestBoard } from './features/merge-requests/components/MergeRequestBoard'
import { useMergeRequestEvents } from './features/merge-requests/hooks/useMergeRequestEvents'

export function App() {
  const { connection, revision } = useMergeRequestEvents()

  return (
    <>
      <AppHeader connection={connection} />
      <MergeRequestBoard revision={revision} />
    </>
  )
}
