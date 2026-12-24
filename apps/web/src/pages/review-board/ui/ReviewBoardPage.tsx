import { AppHeader } from './AppHeader'
import { MergeRequestBoard } from './MergeRequestBoard'
import { useMergeRequestEvents } from '../model/useMergeRequestEvents'
import { useSelectedUser } from '../model/useSelectedUser'

export function ReviewBoardPage() {
  const { connection, revision } = useMergeRequestEvents()

  const { users, userId, usersError, selectUser, retryUsers } = useSelectedUser(revision)

  return (
    <>
      <AppHeader connection={connection} users={users} userId={userId} usersError={usersError}
        onSelectUser={selectUser} onRetryUsers={retryUsers} />
      <MergeRequestBoard revision={revision} userId={userId} />
    </>
  )
}
