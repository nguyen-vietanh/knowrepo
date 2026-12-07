import { Alert, Snackbar } from '@mui/material'

export type Notice = { severity: 'success' | 'error'; message: string }

type NoticeSnackbarProps = {
  notice: Notice | undefined
  onClose: () => void
}

function NoticeSnackbar({ notice, onClose }: NoticeSnackbarProps) {
  return (
    <Snackbar open={notice !== undefined} autoHideDuration={4000} onClose={onClose}>
      <Alert severity={notice?.severity} variant="filled" onClose={onClose}>
        {notice?.message}
      </Alert>
    </Snackbar>
  )
}

export default NoticeSnackbar
