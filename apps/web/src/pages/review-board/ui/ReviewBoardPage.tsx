import { AppHeader } from './AppHeader'
import { MergeRequestBoard } from './MergeRequestBoard'
import { useMergeRequestEvents } from '../model/useMergeRequestEvents'
import type { CurrentUser } from '@/entities/session'

interface ReviewBoardPageProps {
  user: CurrentUser
  onLogout: () => void
  loggingOut: boolean
  logoutError: boolean
  onSessionCheck: () => void
}

export function ReviewBoardPage({ user, onLogout, loggingOut, logoutError, onSessionCheck }: ReviewBoardPageProps) {
  const { connection, revision } = useMergeRequestEvents(onSessionCheck)

  return (
    <>
      <AppHeader connection={connection} onLogout={onLogout}
        loggingOut={loggingOut} logoutError={logoutError} />
      <MergeRequestBoard revision={revision} userId={user.id} />
    </>
  )
}
