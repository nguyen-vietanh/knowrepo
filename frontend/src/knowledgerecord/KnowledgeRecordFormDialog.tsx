import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Stack, TextField } from '@mui/material'
import { useState, type FormEvent } from 'react'
import {
  createKnowledgeRecord,
  updateKnowledgeRecord,
  type ApiError,
  type KnowledgeFieldResponse,
  type KnowledgeRecordResponse,
} from '../api/generated'
import { NO_FIELD_ERRORS, type FieldErrors } from '../error/fieldErrorMessages'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { toRecordFieldErrors } from './recordFieldErrors'
import { toRecordInputs, toRequestValues, type RecordInputs } from './recordValues'

type KnowledgeRecordFormDialogProps = {
  setId: string
  fields: KnowledgeFieldResponse[]
  record?: KnowledgeRecordResponse
  onClose: () => void
  onSaved: () => void
  onRecordNotFound: () => void
  onSetNotFound: () => void
}

type RecordInputProps = {
  field: KnowledgeFieldResponse
  value: string
  error: string | undefined
  autoFocus: boolean
  onChange: (value: string) => void
}

function typeProps(field: KnowledgeFieldResponse) {
  switch (field.type) {
    case 'TEXT':
      return { multiline: true, minRows: 1, maxRows: 6 }
    case 'NUMBER':
      return { slotProps: { htmlInput: { inputMode: 'decimal' } } }
    case 'BOOLEAN':
      return { select: true }
    case 'DATE':
      return { type: 'date', slotProps: { inputLabel: { shrink: true } } }
  }
}

function RecordInput({ field, value, error, autoFocus, onChange }: RecordInputProps) {
  return (
    <TextField
      label={field.label}
      required={field.required}
      value={value}
      onChange={(event) => onChange(event.target.value)}
      error={error !== undefined}
      helperText={error}
      autoFocus={autoFocus}
      {...typeProps(field)}
    >
      {field.type === 'BOOLEAN' && [
        <MenuItem key="" value="">Để trống</MenuItem>,
        <MenuItem key="true" value="true">Có</MenuItem>,
        <MenuItem key="false" value="false">Không</MenuItem>,
      ]}
    </TextField>
  )
}

function KnowledgeRecordFormDialog(
  { setId, fields, record, onClose, onSaved, onRecordNotFound, onSetNotFound }: KnowledgeRecordFormDialogProps,
) {
  const editing = record !== undefined
  const [inputs, setInputs] = useState<RecordInputs>(() => toRecordInputs(fields, record?.values ?? {}))
  const [saving, setSaving] = useState(false)
  const [errors, setErrors] = useState<FieldErrors>(NO_FIELD_ERRORS)

  function save() {
    const values = toRequestValues(fields, inputs)
    return editing
      ? updateKnowledgeRecord({ path: { id: record.id }, body: { values } })
      : createKnowledgeRecord({ path: { setId }, body: { values } })
  }

  function handleError(result: { error: ApiError }) {
    const { error } = result
    if (error.code === 'VALIDATION_FAILED') {
      setErrors(toRecordFieldErrors(error.errors, fields))
    } else if (error.code === 'RECORD_NOT_FOUND') {
      onRecordNotFound()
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
      onSaved()
    } else {
      handleError(result)
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="sm">
      <form noValidate onSubmit={handleSubmit}>
        <DialogTitle>{editing ? 'Sửa bản ghi' : 'Thêm bản ghi'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {errors.form.length > 0 && <Alert severity="error">{errors.form.join(' ')}</Alert>}
            {fields.map((field, index) => (
              <RecordInput
                key={field.key}
                field={field}
                value={inputs[field.key] ?? ''}
                error={errors.fields[field.key]}
                autoFocus={index === 0}
                onChange={(value) => setInputs((current) => ({ ...current, [field.key]: value }))}
              />
            ))}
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

export default KnowledgeRecordFormDialog
