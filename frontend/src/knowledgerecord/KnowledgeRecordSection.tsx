import AddOutlined from '@mui/icons-material/AddOutlined'
import DeleteOutlined from '@mui/icons-material/DeleteOutlined'
import EditOutlined from '@mui/icons-material/EditOutlined'
import {
  Alert,
  Box,
  Button,
  Chip,
  IconButton,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tooltip,
  Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import {
  listKnowledgeRecords,
  type KnowledgeFieldResponse,
  type KnowledgeRecordResponse,
  type RecordEmbeddingResponse,
} from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import type { Notice } from '../layout/NoticeSnackbar'
import { EMBEDDING_STATUS_LABELS } from './embeddingStatusLabels'
import KnowledgeRecordDeleteDialog from './KnowledgeRecordDeleteDialog'
import KnowledgeRecordFormDialog from './KnowledgeRecordFormDialog'
import { formatRecordValue } from './recordValues'

type KnowledgeRecordSectionProps = {
  setId: string
  fields: KnowledgeFieldResponse[] | undefined
  onNotice: (notice: Notice) => void
  onSetNotFound: () => void
}

type RecordPage = {
  request: string
  items: KnowledgeRecordResponse[]
  nextCursor: string | null
}

type KnowledgeRecordTableProps = {
  fields: KnowledgeFieldResponse[]
  records: KnowledgeRecordResponse[]
  onEdit: (record: KnowledgeRecordResponse) => void
  onDelete: (record: KnowledgeRecordResponse) => void
}

const EMBEDDING_STATUS_COLORS: Partial<Record<RecordEmbeddingResponse['status'], 'success' | 'error'>> = {
  DONE: 'success',
  FAILED: 'error',
}

function EmbeddingChip({ embedding }: { embedding: RecordEmbeddingResponse }) {
  const error = embedding.status === 'FAILED' ? embedding.error ?? '' : ''
  return (
    <Tooltip title={error}>
      <Chip size="small" label={EMBEDDING_STATUS_LABELS[embedding.status]} color={EMBEDDING_STATUS_COLORS[embedding.status]} />
    </Tooltip>
  )
}

function RecordValueCell({ field, value }: { field: KnowledgeFieldResponse; value: unknown }) {
  const text = formatRecordValue(field, value)
  if (field.type === 'TEXT') {
    return <TableCell sx={{ maxWidth: 240 }}><Typography variant="body2" noWrap>{text}</Typography></TableCell>
  }
  return <TableCell sx={{ whiteSpace: 'nowrap' }}>{text}</TableCell>
}

function KnowledgeRecordTable({ fields, records, onEdit, onDelete }: KnowledgeRecordTableProps) {
  return (
    <TableContainer>
      <Table aria-label="Bản ghi">
        <TableHead>
          <TableRow>
            {fields.map((field) => <TableCell key={field.key}>{field.label}</TableCell>)}
            <TableCell>Embedding</TableCell>
            <TableCell />
          </TableRow>
        </TableHead>
        <TableBody>
          {records.map((record) => (
            <TableRow key={record.id}>
              {fields.map((field) => <RecordValueCell key={field.key} field={field} value={record.values[field.key]} />)}
              <TableCell><EmbeddingChip embedding={record.embedding} /></TableCell>
              <TableCell align="right" sx={{ whiteSpace: 'nowrap', py: 0 }}>
                <IconButton aria-label="Sửa bản ghi" onClick={() => onEdit(record)}><EditOutlined /></IconButton>
                <IconButton aria-label="Xoá bản ghi" onClick={() => onDelete(record)}><DeleteOutlined /></IconButton>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}

function KnowledgeRecordSection({ setId, fields, onNotice, onSetNotFound }: KnowledgeRecordSectionProps) {
  const [page, setPage] = useState<RecordPage>()
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [loadingMore, setLoadingMore] = useState(false)
  const [creating, setCreating] = useState(false)
  const [editing, setEditing] = useState<KnowledgeRecordResponse>()
  const [deleting, setDeleting] = useState<KnowledgeRecordResponse>()

  const request = JSON.stringify([setId, fields, reloadCount])
  const ready = fields !== undefined && fields.length > 0
  const loading = ready && loadedRequest !== request
  const nextCursor = page?.nextCursor

  useEffect(() => {
    if (!ready) {
      return
    }
    let stale = false
    listKnowledgeRecords({ path: { setId } }).then((response) => {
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
      setPage({ request, items: response.data.items, nextCursor: response.data.nextCursor })
    })
    return () => {
      stale = true
    }
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- request covers setId and fields; the parent's callbacks are new on every render
  }, [request])

  async function loadMore(after: string) {
    setLoadingMore(true)
    const response = await listKnowledgeRecords({ path: { setId }, query: { after } })
    setLoadingMore(false)
    if (response.error !== undefined) {
      console.error(response)
      onNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
      return
    }
    const more = response.data
    setPage((current) => current?.request === request
      ? { ...current, items: [...current.items, ...more.items], nextCursor: more.nextCursor }
      : current)
  }

  function reload() {
    setReloadCount((count) => count + 1)
  }

  function closeDialogs() {
    setCreating(false)
    setEditing(undefined)
  }

  function handleSaved() {
    const message = creating ? 'Đã thêm bản ghi.' : 'Đã lưu thay đổi.'
    closeDialogs()
    onNotice({ severity: 'success', message })
    reload()
  }

  function handleRecordNotFound() {
    closeDialogs()
    onNotice({ severity: 'error', message: 'Bản ghi không còn tồn tại.' })
    reload()
  }

  function handleDeleted() {
    setDeleting(undefined)
    onNotice({ severity: 'success', message: 'Đã xoá bản ghi.' })
    reload()
  }

  function handleSetNotFound() {
    closeDialogs()
    onSetNotFound()
  }

  return (
    <Stack spacing={2} sx={{ pt: 2 }}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h6" component="h2">Bản ghi</Typography>
        {fields && (
          <Button variant="contained" startIcon={<AddOutlined />} disabled={!ready} onClick={() => setCreating(true)}>
            Thêm bản ghi
          </Button>
        )}
      </Stack>
      {fields?.length === 0 && (
        <Typography color="text.secondary">Hãy thêm trường dữ liệu trước khi nhập bản ghi.</Typography>
      )}
      {ready && (
        <>
          {failed && (
            <Alert
              severity="error"
              action={<Button color="inherit" size="small" onClick={reload}>Thử lại</Button>}
            >
              {GENERIC_ERROR_MESSAGE}
            </Alert>
          )}
          <Box sx={{ height: 4 }}>{loading && <LinearProgress />}</Box>
          {page?.items.length === 0 && <Typography color="text.secondary">Tập này chưa có bản ghi nào.</Typography>}
          {page && page.items.length > 0 && (
            <KnowledgeRecordTable fields={fields} records={page.items} onEdit={setEditing} onDelete={setDeleting} />
          )}
          {nextCursor && (
            <Box sx={{ display: 'flex', justifyContent: 'center' }}>
              <Button loading={loadingMore} onClick={() => loadMore(nextCursor)}>Tải thêm</Button>
            </Box>
          )}
        </>
      )}
      {fields && (creating || editing) && (
        <KnowledgeRecordFormDialog
          setId={setId}
          fields={fields}
          record={editing}
          onClose={closeDialogs}
          onSaved={handleSaved}
          onRecordNotFound={handleRecordNotFound}
          onSetNotFound={handleSetNotFound}
        />
      )}
      {deleting && (
        <KnowledgeRecordDeleteDialog
          record={deleting}
          onClose={() => setDeleting(undefined)}
          onDeleted={handleDeleted}
        />
      )}
    </Stack>
  )
}

export default KnowledgeRecordSection
