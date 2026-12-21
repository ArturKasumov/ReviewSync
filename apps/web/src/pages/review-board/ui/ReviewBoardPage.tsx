import { AppHeader } from './AppHeader'
import { MergeRequestBoard } from './MergeRequestBoard'
import { useMergeRequestEvents } from '../model/useMergeRequestEvents'

export function ReviewBoardPage() {
  const { connection, revision } = useMergeRequestEvents()

  return (
    <>
      <AppHeader connection={connection} />
      <MergeRequestBoard revision={revision} />
    </>
  )
}
