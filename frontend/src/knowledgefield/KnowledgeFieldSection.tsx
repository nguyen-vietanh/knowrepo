import AddOutlined from '@mui/icons-material/AddOutlined'
import DeleteOutlined from '@mui/icons-material/DeleteOutlined'
import EditOutlined from '@mui/icons-material/EditOutlined'
import {
  Alert,
  Box,
  Button,
  IconButton,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { listKnowledgeFields, type KnowledgeFieldResponse } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import type { Notice } from '../layout/NoticeSnackbar'
import { FIELD_TYPE_LABELS } from './fieldTypeLabels'

type KnowledgeFieldSectionProps = {
  setId: string
  onNotice: (notice: Notice) => void
  onSetNotFound: () => void
}

type KnowledgeFieldTableProps = {
  fields: KnowledgeFieldResponse[]
}

function KnowledgeFieldTable({ fields }: KnowledgeFieldTableProps) {
  return (
    <Table sx={{ tableLayout: 'fixed' }}>
      <TableHead>
        <TableRow>
          <TableCell sx={{ width: '25%' }}>Key</TableCell>
          <TableCell>Tên hiển thị</TableCell>
          <TableCell sx={{ width: 120 }}>Kiểu</TableCell>
          <TableCell sx={{ width: 100 }}>Bắt buộc</TableCell>
          <TableCell sx={{ width: 120 }} />
        </TableRow>
      </TableHead>
      <TableBody>
        {fields.map((field) => (
          <TableRow key={field.key}>
            <TableCell sx={{ fontFamily: 'monospace', overflowWrap: 'anywhere' }}>{field.key}</TableCell>
            <TableCell sx={{ overflowWrap: 'anywhere' }}>{field.label}</TableCell>
            <TableCell>{FIELD_TYPE_LABELS[field.type]}</TableCell>
            <TableCell>{field.required ? 'Có' : ''}</TableCell>
            <TableCell align="right" sx={{ whiteSpace: 'nowrap', py: 0 }}>
              <IconButton aria-label={`Sửa ${field.key}`}>
                <EditOutlined />
              </IconButton>
              <IconButton aria-label={`Xoá ${field.key}`}>
                <DeleteOutlined />
              </IconButton>
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}

function KnowledgeFieldSection({ setId, onNotice, onSetNotFound }: KnowledgeFieldSectionProps) {
  const [fields, setFields] = useState<KnowledgeFieldResponse[]>()
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)

  const request = JSON.stringify([setId, reloadCount])
  const loading = loadedRequest !== request

  useEffect(() => {
    let stale = false
    listKnowledgeFields({ path: { setId } }).then((response) => {
      if (stale) {
        return
      }
      setLoadedRequest(request)
      if (response.error?.code === 'SET_NOT_FOUND') {
        onSetNotFound()
        return
      }
      if (response.error !== undefined) {
        console.error(response)
        setFailed(true)
        onNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
        return
      }
      setFailed(false)
      setFields(response.data)
    })
    return () => {
      stale = true
    }
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- the parent's callbacks are new on every render
  }, [setId, request])

  return (
    <Stack spacing={2} sx={{ pt: 2 }}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h6" component="h2">Trường dữ liệu</Typography>
        <Button variant="contained" startIcon={<AddOutlined />}>Thêm trường</Button>
      </Stack>
      {failed && (
        <Alert
          severity="error"
          action={<Button color="inherit" size="small" onClick={() => setReloadCount((count) => count + 1)}>Thử lại</Button>}
        >
          {GENERIC_ERROR_MESSAGE}
        </Alert>
      )}
      <Box sx={{ height: 4 }}>{loading && <LinearProgress />}</Box>
      {fields?.length === 0 && <Typography color="text.secondary">Tập này chưa có trường dữ liệu nào.</Typography>}
      {fields && fields.length > 0 && <KnowledgeFieldTable fields={fields} />}
    </Stack>
  )
}

export default KnowledgeFieldSection
