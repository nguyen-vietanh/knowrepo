import {
  Alert,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { useState, type FormEvent } from 'react'
import {
  updateContentTemplate,
  type ApiError,
  type ContentTemplateResponse,
  type KnowledgeFieldResponse,
} from '../api/generated'
import { NO_FIELD_ERRORS, toFieldErrors, type FieldErrors } from '../error/fieldErrorMessages'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'

const FORM_FIELDS = ['contentTemplate'] as const

const HINT = 'Dùng {{key}} để chèn giá trị của trường. Khi template đổi, mọi bản ghi của tập sẽ được embed lại.'

type ContentTemplateFormDialogProps = {
  setId: string
  contentTemplate: string | null
  fields?: KnowledgeFieldResponse[]
  onClose: () => void
  onSaved: (saved: ContentTemplateResponse) => void
  onSetNotFound: () => void
}

function FieldKeys({ fields }: { fields?: KnowledgeFieldResponse[] }) {
  if (!fields || fields.length === 0) {
    return <Typography variant="body2" color="text.secondary">Tập chưa có trường dữ liệu nào.</Typography>
  }
  return (
    <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap', alignItems: 'center' }}>
      <Typography variant="body2" color="text.secondary">Key dùng được:</Typography>
      {fields.map((field) => (
        <Chip key={field.key} size="small" label={field.key} sx={{ fontFamily: 'monospace' }} />
      ))}
    </Stack>
  )
}

function ContentTemplateFormDialog(
  { setId, contentTemplate, fields, onClose, onSaved, onSetNotFound }: ContentTemplateFormDialogProps,
) {
  const [text, setText] = useState(contentTemplate ?? '')
  const [saving, setSaving] = useState(false)
  const [errors, setErrors] = useState<FieldErrors>(NO_FIELD_ERRORS)

  function handleError(result: { error: ApiError }) {
    const { error } = result
    if (error.code === 'VALIDATION_FAILED') {
      setErrors(toFieldErrors(error.errors, FORM_FIELDS))
    } else if (error.code === 'SET_NOT_FOUND') {
      onSetNotFound()
    } else {
      console.error(result)
      setErrors({ fields: {}, form: [GENERIC_ERROR_MESSAGE] })
    }
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setErrors(NO_FIELD_ERRORS)
    const result = await updateContentTemplate({ path: { setId }, body: { contentTemplate: text } })
    setSaving(false)
    if (result.error === undefined) {
      onSaved(result.data)
    } else {
      handleError(result)
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="md">
      <form onSubmit={handleSubmit}>
        <DialogTitle>Sửa template nội dung</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {errors.form.length > 0 && <Alert severity="error">{errors.form.join(' ')}</Alert>}
            <TextField
              label="Template"
              value={text}
              onChange={(event) => setText(event.target.value)}
              error={errors.fields.contentTemplate !== undefined}
              helperText={errors.fields.contentTemplate ?? HINT}
              multiline
              minRows={6}
              autoFocus
              slotProps={{ htmlInput: { sx: { fontFamily: 'monospace' } } }}
            />
            <FieldKeys fields={fields} />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose} disabled={saving}>Huỷ</Button>
          <Button type="submit" variant="contained" loading={saving} disabled={saving}>Lưu</Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default ContentTemplateFormDialog
