import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField } from '@mui/material'
import { useState, type FormEvent } from 'react'
import {
  createKnowledgeTemplate,
  updateKnowledgeTemplate,
  type KnowledgeTemplateRequest,
  type KnowledgeTemplateResponse,
} from '../api/generated'
import { NO_FIELD_ERRORS, toFieldErrors, type FieldErrors } from '../error/fieldErrorMessages'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'

const FORM_FIELDS = ['name', 'description'] as const

type KnowledgeTemplateFormDialogProps = {
  template?: KnowledgeTemplateResponse
  onClose: () => void
  onSaved: (saved: KnowledgeTemplateResponse) => void
  onNotFound: () => void
}

function saveTemplate(template: KnowledgeTemplateResponse | undefined, body: KnowledgeTemplateRequest) {
  return template
    ? updateKnowledgeTemplate({ path: { id: template.id }, body })
    : createKnowledgeTemplate({ body })
}

function KnowledgeTemplateFormDialog({ template, onClose, onSaved, onNotFound }: KnowledgeTemplateFormDialogProps) {
  const [name, setName] = useState(template?.name ?? '')
  const [description, setDescription] = useState(template?.description ?? '')
  const [saving, setSaving] = useState(false)
  const [errors, setErrors] = useState<FieldErrors>(NO_FIELD_ERRORS)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setErrors(NO_FIELD_ERRORS)
    const result = await saveTemplate(template, { name, description })
    setSaving(false)
    if (result.error === undefined) {
      onSaved(result.data)
    } else if (result.error.code === 'VALIDATION_FAILED') {
      setErrors(toFieldErrors(result.error.errors, FORM_FIELDS))
    } else if (result.error.code === 'TEMPLATE_NOT_FOUND') {
      onNotFound()
    } else {
      console.error(result)
      setErrors({ fields: {}, form: [GENERIC_ERROR_MESSAGE] })
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="sm">
      <form onSubmit={handleSubmit}>
        <DialogTitle>{template ? 'Sửa mẫu tri thức' : 'Tạo mẫu tri thức'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {errors.form.length > 0 && <Alert severity="error">{errors.form.join(' ')}</Alert>}
            <TextField
              label="Tên"
              value={name}
              onChange={(event) => setName(event.target.value)}
              error={errors.fields.name !== undefined}
              helperText={errors.fields.name}
              autoFocus
            />
            <TextField
              label="Mô tả"
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              error={errors.fields.description !== undefined}
              helperText={errors.fields.description}
              multiline
              minRows={3}
              maxRows={6}
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose} disabled={saving}>Huỷ</Button>
          <Button type="submit" variant="contained" loading={saving} disabled={saving}>
            {template ? 'Lưu' : 'Tạo'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default KnowledgeTemplateFormDialog
