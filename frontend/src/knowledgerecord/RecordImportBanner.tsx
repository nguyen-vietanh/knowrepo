import { Alert } from '@mui/material'
import type { KnowledgeFieldResponse, RecordImportResponse } from '../api/generated'
import type { Notice } from '../layout/NoticeSnackbar'

type RecordImportBannerProps = {
  recordImport: RecordImportResponse
  fields: KnowledgeFieldResponse[]
  onUpdate: (recordImport: RecordImportResponse) => void
  onClose: () => void
  onNotice: (notice: Notice) => void
}

function RecordImportBanner({ recordImport }: RecordImportBannerProps) {
  return <Alert severity="info">{`Đang nhập “${recordImport.fileName}”…`}</Alert>
}

export default RecordImportBanner
