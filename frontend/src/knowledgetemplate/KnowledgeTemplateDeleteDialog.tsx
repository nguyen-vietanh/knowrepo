import { Alert, Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Stack } from '@mui/material'
import { useState } from 'react'
import { deleteKnowledgeTemplate, type KnowledgeTemplateResponse } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'

type KnowledgeTemplateDeleteDialogProps = {
  template: KnowledgeTemplateResponse
  onClose: () => void
  onDeleted: () => void
}

function KnowledgeTemplateDeleteDialog({ template, onClose, onDeleted }: KnowledgeTemplateDeleteDialogProps) {
  const [deleting, setDeleting] = useState(false)
  const [failed, setFailed] = useState(false)

  async function handleDelete() {
    setDeleting(true)
    setFailed(false)
    const result = await deleteKnowledgeTemplate({ path: { id: template.id } })
    setDeleting(false)
    if (result.error === undefined || result.error.code === 'TEMPLATE_NOT_FOUND') {
      onDeleted()
    } else {
      console.error(result)
      setFailed(true)
    }
  }

  return (
    <Dialog open onClose={deleting ? undefined : onClose}>
      <DialogTitle>{`Xoá mẫu “${template.name}”?`}</DialogTitle>
      <DialogContent>
        <Stack spacing={2}>
          {failed && <Alert severity="error">{GENERIC_ERROR_MESSAGE}</Alert>}
          <DialogContentText>
            Mọi tập tri thức và bản ghi trong mẫu này cũng sẽ bị xoá. Không thể hoàn tác.
          </DialogContentText>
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

export default KnowledgeTemplateDeleteDialog
