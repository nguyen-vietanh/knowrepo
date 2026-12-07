import { Alert, Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Stack } from '@mui/material'
import { useState } from 'react'
import type { ApiError } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'

type ConfirmDeleteDialogProps = {
  title: string
  warning: string
  notFoundCode: ApiError['code']
  remove: () => Promise<{ error?: ApiError }>
  errorMessages?: Partial<Record<ApiError['code'], string>>
  onClose: () => void
  onDeleted: () => void
}

function ConfirmDeleteDialog(
  { title, warning, notFoundCode, remove, errorMessages, onClose, onDeleted }: ConfirmDeleteDialogProps,
) {
  const [deleting, setDeleting] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string>()

  async function handleDelete() {
    setDeleting(true)
    setErrorMessage(undefined)
    const result = await remove()
    setDeleting(false)
    if (result.error === undefined || result.error.code === notFoundCode) {
      onDeleted()
      return
    }
    const mapped = errorMessages?.[result.error.code]
    if (mapped === undefined) {
      console.error(result)
    }
    setErrorMessage(mapped ?? GENERIC_ERROR_MESSAGE)
  }

  return (
    <Dialog open onClose={deleting ? undefined : onClose}>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        <Stack spacing={2}>
          {errorMessage && <Alert severity="error">{errorMessage}</Alert>}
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
