import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField } from '@mui/material'
import { useState, type FormEvent } from 'react'
import type { ApiError } from '../api/generated'
import { NO_FIELD_ERRORS, toFieldErrors, type FieldErrors } from '../error/fieldErrorMessages'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'

const FORM_FIELDS = ['name', 'description'] as const

export type NameDescription = { name: string; description: string }

export type SdkResult<T> = { data: T; error: undefined } | { data: undefined; error: ApiError }

type NameDescriptionFormDialogProps<T> = {
  title: string
  submitLabel: string
  initial?: { name: string; description?: string }
  notFoundCode: ApiError['code']
  save: (body: NameDescription) => Promise<SdkResult<T>>
  onClose: () => void
  onSaved: (saved: T) => void
  onNotFound: () => void
}

function NameDescriptionFormDialog<T>({
  title,
  submitLabel,
  initial,
  notFoundCode,
  save,
  onClose,
  onSaved,
  onNotFound,
}: NameDescriptionFormDialogProps<T>) {
  const [name, setName] = useState(initial?.name ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [saving, setSaving] = useState(false)
  const [errors, setErrors] = useState<FieldErrors>(NO_FIELD_ERRORS)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setErrors(NO_FIELD_ERRORS)
    const result = await save({ name, description })
    setSaving(false)
    if (result.error === undefined) {
      onSaved(result.data)
    } else if (result.error.code === 'VALIDATION_FAILED') {
      setErrors(toFieldErrors(result.error.errors, FORM_FIELDS))
    } else if (result.error.code === notFoundCode) {
      onNotFound()
    } else {
      console.error(result)
      setErrors({ fields: {}, form: [GENERIC_ERROR_MESSAGE] })
    }
  }

  return (
    <Dialog open onClose={saving ? undefined : onClose} fullWidth maxWidth="sm">
      <form onSubmit={handleSubmit}>
        <DialogTitle>{title}</DialogTitle>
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
            {submitLabel}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}

export default NameDescriptionFormDialog
