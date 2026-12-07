import { Alert, Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Stack } from '@mui/material'
import { useState } from 'react'
import type { ApiError } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'

type ConfirmDeleteDialogProps = {
  title: string
  warning: string
  notFoundCode: ApiError['code']
  remove: () => Promise<{ error?: ApiError }>
  onClose: () => void
  onDeleted: () => void
}

function ConfirmDeleteDialog({ title, warning, notFoundCode, remove, onClose, onDeleted }: ConfirmDeleteDialogProps) {
  const [deleting, setDeleting] = useState(false)
  const [failed, setFailed] = useState(false)

  async function handleDelete() {
    setDeleting(true)
    setFailed(false)
    const result = await remove()
    setDeleting(false)
    if (result.error === undefined || result.error.code === notFoundCode) {
      onDeleted()
    } else {
      console.error(result)
      setFailed(true)
    }
  }

  return (
    <Dialog open onClose={deleting ? undefined : onClose}>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        <Stack spacing={2}>
          {failed && <Alert severity="error">{GENERIC_ERROR_MESSAGE}</Alert>}
          <DialogContentText>{warning}</DialogContentText>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={deleting}>Huỷ</Button>
        <Button color="error" variant="contained" onClick={handleDelete} loading={deleting} disabled={deleting}>
          Xoá
        </Button>
      </DialogActions>
    </Dialog>
  )
}

export default ConfirmDeleteDialog
