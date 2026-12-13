import { Alert, AlertTitle, Box } from '@mui/material'
import { useEffect, useState } from 'react'
import { getRecordImport, type KnowledgeFieldResponse, type RecordImportResponse } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import type { Notice } from '../layout/NoticeSnackbar'
import { toImportErrorMessages } from './recordImportErrors'

type RecordImportBannerProps = {
  recordImport: RecordImportResponse
  fields: KnowledgeFieldResponse[]
  onUpdate: (recordImport: RecordImportResponse) => void
  onClose: () => void
  onNotice: (notice: Notice) => void
}

const POLL_INTERVAL_MS = 2000
const MAX_UNCHANGED_POLLS = 15

function failureMessages(recordImport: RecordImportResponse, fields: KnowledgeFieldResponse[]): string[] {
  return recordImport.errors.length > 0
    ? toImportErrorMessages(recordImport.errors, fields)
    : [GENERIC_ERROR_MESSAGE]
}

function RecordImportBanner({ recordImport, fields, onUpdate, onClose, onNotice }: RecordImportBannerProps) {
  const [unchangedPolls, setUnchangedPolls] = useState(0)
  const failed = recordImport.status === 'FAILED'

  function giveUp() {
    const message = `Việc nhập “${recordImport.fileName}” vẫn chưa xong. Hãy tải lại trang sau ít phút để xem kết quả.`
    onNotice({ severity: 'error', message })
    onClose()
  }

  useEffect(() => {
    if (failed) {
      return
    }
    let stale = false
    const timeout = setTimeout(() => {
      getRecordImport({ path: { id: recordImport.id } }).then((response) => {
        if (stale) {
          return
        }
        if (response.error !== undefined) {
          console.error(response)
          onNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
          onClose()
          return
        }
        const unchanged = response.data.status === recordImport.status
        if (unchanged && unchangedPolls + 1 >= MAX_UNCHANGED_POLLS) {
          giveUp()
          return
        }
        setUnchangedPolls(unchanged ? unchangedPolls + 1 : 0)
        onUpdate(response.data)
      })
    }, POLL_INTERVAL_MS)
    return () => {
      stale = true
      clearTimeout(timeout)
    }
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- each new state of the import schedules the next poll; the parent's callbacks are new on every render
  }, [recordImport])

  if (!failed) {
    return <Alert severity="info">{`Đang nhập “${recordImport.fileName}”…`}</Alert>
  }
  return (
    <Alert severity="error" onClose={onClose}>
      <AlertTitle>{`Không nhập được “${recordImport.fileName}”. Chưa có bản ghi nào được thêm.`}</AlertTitle>
      <Box component="ul" sx={{ m: 0, pl: 2 }}>
        {failureMessages(recordImport, fields).map((message, index) => <li key={index}>{message}</li>)}
      </Box>
    </Alert>
  )
}

export default RecordImportBanner
