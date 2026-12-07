import AddOutlined from '@mui/icons-material/AddOutlined'
import { Alert, Box, Button, LinearProgress, Pagination, Stack, TextField, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  searchKnowledgeTemplates,
  type KnowledgeTemplateResponse,
  type PagedModelKnowledgeTemplateResponse,
} from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import NoticeSnackbar, { type Notice } from '../layout/NoticeSnackbar'
import KnowledgeTemplateDeleteDialog from './KnowledgeTemplateDeleteDialog'
import KnowledgeTemplateFormDialog from './KnowledgeTemplateFormDialog'
import KnowledgeTemplateTable from './KnowledgeTemplateTable'

const SEARCH_DELAY_MS = 300

function parsePage(value: string | null): number {
  const page = Number(value)
  return value !== null && Number.isInteger(page) && page >= 0 ? page : 0
}

function withPage(params: URLSearchParams, page: number): URLSearchParams {
  if (page === 0) {
    params.delete('page')
  } else {
    params.set('page', String(page))
  }
  return params
}

function emptyMessage(q: string): string {
  return q ? `Không có mẫu nào khớp với “${q}”.` : 'Chưa có mẫu tri thức nào.'
}

function KnowledgeTemplateListPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const q = searchParams.get('q') ?? ''
  const page = parsePage(searchParams.get('page'))

  const [searchText, setSearchText] = useState(q)
  const [lastQ, setLastQ] = useState(q)
  const [result, setResult] = useState<PagedModelKnowledgeTemplateResponse>()
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [notice, setNotice] = useState<Notice>()
  const [creating, setCreating] = useState(false)
  const [editing, setEditing] = useState<KnowledgeTemplateResponse>()
  const [deleting, setDeleting] = useState<KnowledgeTemplateResponse>()

  if (q !== lastQ) {
    setLastQ(q)
    setSearchText(q)
  }

  function goToPage(target: number) {
    setSearchParams((params) => withPage(params, target))
  }

  function reload(message: string) {
    setNotice({ severity: 'success', message })
    setReloadCount((count) => count + 1)
  }

  useEffect(() => {
    if (searchText === q) {
      return
    }
    const timer = setTimeout(() => setSearchParams(searchText ? { q: searchText } : {}, { replace: true }), SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [searchText, q, setSearchParams])

  const request = JSON.stringify([q, page, reloadCount])
  const loading = loadedRequest !== request

  useEffect(() => {
    let stale = false
    searchKnowledgeTemplates({ query: { q: q || undefined, page } }).then((response) => {
      if (stale) {
        return
      }
      setLoadedRequest(request)
      if (response.error !== undefined) {
        console.error(response)
        setFailed(true)
        setNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
        return
      }
      setFailed(false)
      setResult(response.data)
      const lastPage = Math.max(response.data.page.totalPages - 1, 0)
      if (page > lastPage) {
        setSearchParams((params) => withPage(params, lastPage), { replace: true })
      }
    })
    return () => {
      stale = true
    }
  }, [q, page, request, setSearchParams])

  function handleCreated() {
    setCreating(false)
    setSearchParams({})
    reload('Đã tạo mẫu tri thức.')
  }

  function handleEdited() {
    setEditing(undefined)
    reload('Đã lưu thay đổi.')
  }

  function handleEditNotFound() {
    setEditing(undefined)
    setNotice({ severity: 'error', message: 'Mẫu tri thức không còn tồn tại.' })
    setReloadCount((count) => count + 1)
  }

  function handleDeleted() {
    setDeleting(undefined)
    reload('Đã xoá mẫu tri thức.')
  }

  const templates = result?.content ?? []
  const totalPages = result?.page.totalPages ?? 0

  return (
    <Stack spacing={2}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h5" component="h1">Mẫu tri thức</Typography>
        <Button variant="contained" startIcon={<AddOutlined />} onClick={() => setCreating(true)}>Tạo mẫu</Button>
      </Stack>
      <TextField
        label="Tìm theo tên"
        size="small"
        value={searchText}
        onChange={(event) => setSearchText(event.target.value)}
      />
      {failed && (
        <Alert
          severity="error"
          action={<Button color="inherit" size="small" onClick={() => setReloadCount((count) => count + 1)}>Thử lại</Button>}
        >
          {GENERIC_ERROR_MESSAGE}
        </Alert>
      )}
      <Box sx={{ height: 4 }}>{loading && <LinearProgress />}</Box>
      {result && templates.length === 0 && <Typography color="text.secondary">{emptyMessage(q)}</Typography>}
      {templates.length > 0 && (
        <KnowledgeTemplateTable templates={templates} onEdit={setEditing} onDelete={setDeleting} />
      )}
      {totalPages > 1 && (
        <Pagination
          sx={{ alignSelf: 'center' }}
          count={totalPages}
          page={page + 1}
          onChange={(_, shown) => goToPage(shown - 1)}
        />
      )}
      {creating && (
        <KnowledgeTemplateFormDialog onClose={() => setCreating(false)} onSaved={handleCreated} onNotFound={handleCreated} />
      )}
      {editing && (
        <KnowledgeTemplateFormDialog
          template={editing}
          onClose={() => setEditing(undefined)}
          onSaved={handleEdited}
          onNotFound={handleEditNotFound}
        />
      )}
      {deleting && (
        <KnowledgeTemplateDeleteDialog template={deleting} onClose={() => setDeleting(undefined)} onDeleted={handleDeleted} />
      )}
      <NoticeSnackbar notice={notice} onClose={() => setNotice(undefined)} />
    </Stack>
  )
}

export default KnowledgeTemplateListPage
