import {
  Alert,
  Button,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  MenuItem,
  Stack,
  TextField,
} from '@mui/material'
import { useState, type FormEvent } from 'react'
import {
  createKnowledgeField,
  updateKnowledgeField,
  type ApiError,
  type KnowledgeFieldResponse,
} from '../api/generated'
import { NO_FIELD_ERRORS, toFieldErrors, type FieldErrors } from '../error/fieldErrorMessages'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { FIELD_TYPE_LABELS } from './fieldTypeLabels'

const FORM_FIELDS = ['key', 'label', 'type', 'required'] as const

const KEY_HINT = 'Không đổi được sau khi tạo.'

type FieldType = KnowledgeFieldResponse['type']

type KnowledgeFieldFormDialogProps = {
  setId: string
  field?: KnowledgeFieldResponse
  onClose: () => void
  onSaved: (saved: KnowledgeFieldResponse) => void
  onFieldNotFound: () => void
  onSetNotFound: () => void
}

function setHasRecordsMessage(editing: boolean): string {
  return editing
    ? 'Tập đã có bản ghi nên chỉ đổi được tên hiển thị.'
    : 'Tập đã có bản ghi nên không thêm được trường bắt buộc.'
}

function KnowledgeFieldFormDialog(
  { setId, field, onClose, onSaved, onFieldNotFound, onSetNotFound }: KnowledgeFieldFormDialogProps,
) {
  const editing = field !== undefined
  const [key, setKey] = useState(field?.key ?? '')
  const [label, setLabel] = useState(field?.label ?? '')
  const [type, setType] = useState<FieldType>(field?.type ?? 'TEXT')
  const [required, setRequired] = useState(field?.required ?? false)
  const [saving, setSaving] = useState(false)
  const [errors, setErrors] = useState<FieldErrors>(NO_FIELD_ERRORS)

  function save() {
    return editing
      ? updateKnowledgeField({ path: { setId, key: field.key }, body: { label, type, required } })
      : createKnowledgeField({ path: { setId }, body: { key, label, type, required } })
  }

  function handleError(result: { error: ApiError }) {
    const { error } = result
    if (error.code === 'VALIDATION_FAILED') {
      setErrors(toFieldErrors(error.errors, FORM_FIELDS))
    } else if (error.code === 'FIELD_KEY_TAKEN') {
      setErrors({ fields: { key: 'Key này đã có trong tập.' }, form: [] })
    } else if (error.code === 'SET_HAS_RECORDS') {
      setErrors({ fields: {}, form: [setHasRecordsMessage(editing)] })
    } else if (error.code === 'FIELD_NOT_FOUND') {
      onFieldNotFound()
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
    const result = await save()
    setSaving(false)
    if (result.error === undefined) {
      onSaved(result.data)
    } else {
      handleError(result)
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="sm">
      <form onSubmit={handleSubmit}>
        <DialogTitle>{editing ? 'Sửa trường dữ liệu' : 'Thêm trường dữ liệu'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {errors.form.length > 0 && <Alert severity="error">{errors.form.join(' ')}</Alert>}
            <TextField
              label="Key"
              value={key}
              onChange={(event) => setKey(event.target.value)}
              error={errors.fields.key !== undefined}
              helperText={errors.fields.key ?? (editing ? undefined : KEY_HINT)}
              disabled={editing}
              autoFocus={!editing}
              slotProps={{ htmlInput: { sx: { fontFamily: 'monospace' } } }}
            />
            <TextField
              label="Tên hiển thị"
              value={label}
              onChange={(event) => setLabel(event.target.value)}
              error={errors.fields.label !== undefined}
              helperText={errors.fields.label}
              autoFocus={editing}
            />
            <TextField
              select
              label="Kiểu"
              value={type}
              onChange={(event) => setType(event.target.value as FieldType)}
              error={errors.fields.type !== undefined}
              helperText={errors.fields.type}
            >
              {Object.entries(FIELD_TYPE_LABELS).map(([value, text]) => (
                <MenuItem key={value} value={value}>{text}</MenuItem>
              ))}
            </TextField>
            <FormControlLabel
              control={<Checkbox checked={required} onChange={(event) => setRequired(event.target.checked)} />}
              label="Bắt buộc"
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose} disabled={saving}>Huỷ</Button>
          <Button type="submit" variant="contained" loading={saving} disabled={saving}>
            {editing ? 'Lưu' : 'Thêm'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default KnowledgeFieldFormDialog
