import UploadFileOutlined from '@mui/icons-material/UploadFileOutlined'
import { Button } from '@mui/material'
import { useState, type ChangeEvent } from 'react'
import { importKnowledgeRecords, type ApiError, type RecordImportResponse } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import type { Notice } from '../layout/NoticeSnackbar'

type RecordImportButtonProps = {
  setId: string
  disabled: boolean
  onStarted: (recordImport: RecordImportResponse) => void
  onNotice: (notice: Notice) => void
  onSetNotFound: () => void
}

const PAYLOAD_TOO_LARGE = 413

function RecordImportButton({ setId, disabled, onStarted, onNotice, onSetNotFound }: RecordImportButtonProps) {
  const [uploading, setUploading] = useState(false)

  async function upload(file: File) {
    setUploading(true)
    const response = await importKnowledgeRecords({ path: { setId }, body: { file } })
    setUploading(false)
    // A 413 comes without an ApiError body, so the error is only typed as unknown.
    const error = response.error as ApiError | undefined
    if (response.data !== undefined) {
      onStarted(response.data)
    } else if (error?.code === 'SET_NOT_FOUND') {
      onSetNotFound()
    } else if (response.status === PAYLOAD_TOO_LARGE) {
      onNotice({ severity: 'error', message: 'File quá lớn.' })
    } else {
      console.error(response)
      onNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
    }
  }

  function handleChange(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (file !== undefined) {
      upload(file)
    }
  }

  return (
    <Button
      component="label"
      variant="outlined"
      startIcon={<UploadFileOutlined />}
      disabled={disabled}
      loading={uploading}
    >
      Nhập CSV
      <input type="file" accept=".csv,text/csv" hidden disabled={disabled || uploading} onChange={handleChange} />
    </Button>
  )
}

export default RecordImportButton
