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
import KnowledgeFieldDeleteDialog from './KnowledgeFieldDeleteDialog'
import KnowledgeFieldFormDialog from './KnowledgeFieldFormDialog'

type KnowledgeFieldSectionProps = {
  setId: string
  onFieldsLoaded: (fields: KnowledgeFieldResponse[]) => void
  onNotice: (notice: Notice) => void
  onSetNotFound: () => void
}

type KnowledgeFieldTableProps = {
  fields: KnowledgeFieldResponse[]
  onEdit: (field: KnowledgeFieldResponse) => void
  onDelete: (field: KnowledgeFieldResponse) => void
}

function KnowledgeFieldTable({ fields, onEdit, onDelete }: KnowledgeFieldTableProps) {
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
              <IconButton aria-label={`Sửa ${field.key}`} onClick={() => onEdit(field)}>
                <EditOutlined />
              </IconButton>
              <IconButton aria-label={`Xoá ${field.key}`} onClick={() => onDelete(field)}>
                <DeleteOutlined />
              </IconButton>
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  )
}

function KnowledgeFieldSection({ setId, onFieldsLoaded, onNotice, onSetNotFound }: KnowledgeFieldSectionProps) {
  const [fields, setFields] = useState<KnowledgeFieldResponse[]>()
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [creating, setCreating] = useState(false)
  const [editing, setEditing] = useState<KnowledgeFieldResponse>()
  const [deleting, setDeleting] = useState<KnowledgeFieldResponse>()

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
      onFieldsLoaded(response.data)
    })
    return () => {
      stale = true
    }
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- the parent's callbacks are new on every render
  }, [setId, request])

  function reload(message: string) {
    onNotice({ severity: 'success', message })
    setReloadCount((count) => count + 1)
  }

  function closeDialogs() {
    setCreating(false)
    setEditing(undefined)
  }

  function handleSaved() {
    const message = creating ? 'Đã thêm trường dữ liệu.' : 'Đã lưu thay đổi.'
    closeDialogs()
    reload(message)
  }

  function handleFieldNotFound() {
    closeDialogs()
    onNotice({ severity: 'error', message: 'Trường dữ liệu không còn tồn tại.' })
    setReloadCount((count) => count + 1)
  }

  function handleDeleted() {
    setDeleting(undefined)
    reload('Đã xoá trường dữ liệu.')
  }

  function handleSetNotFound() {
    closeDialogs()
    onSetNotFound()
  }

  return (
    <Stack spacing={2} sx={{ pt: 2 }}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h6" component="h2">Trường dữ liệu</Typography>
        <Button variant="contained" startIcon={<AddOutlined />} onClick={() => setCreating(true)}>Thêm trường</Button>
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
      {fields && fields.length > 0 && (
        <KnowledgeFieldTable fields={fields} onEdit={setEditing} onDelete={setDeleting} />
      )}
      {(creating || editing) && (
        <KnowledgeFieldFormDialog
          setId={setId}
          field={editing}
          onClose={closeDialogs}
          onSaved={handleSaved}
          onFieldNotFound={handleFieldNotFound}
          onSetNotFound={handleSetNotFound}
        />
      )}
      {deleting && (
        <KnowledgeFieldDeleteDialog
          setId={setId}
          field={deleting}
          onClose={() => setDeleting(undefined)}
          onDeleted={handleDeleted}
        />
      )}
    </Stack>
  )
}

export default KnowledgeFieldSection
