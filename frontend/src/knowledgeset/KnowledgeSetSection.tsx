import AddOutlined from '@mui/icons-material/AddOutlined'
import { Alert, Box, Button, LinearProgress, Pagination, Stack, TextField, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  searchKnowledgeSets,
  type KnowledgeSetResponse,
  type PagedModelKnowledgeSetResponse,
} from '../api/generated'
import NamedItemTable from '../common/NamedItemTable'
import { parsePage, withPage } from '../common/pageParams'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import type { Notice } from '../layout/NoticeSnackbar'
import KnowledgeSetDeleteDialog from './KnowledgeSetDeleteDialog'
import KnowledgeSetFormDialog from './KnowledgeSetFormDialog'

const SEARCH_DELAY_MS = 300

type KnowledgeSetSectionProps = {
  templateId: string
  onNotice: (notice: Notice) => void
  onTemplateNotFound: () => void
}

function emptyMessage(q: string): string {
  return q ? `Không có tập nào khớp với “${q}”.` : 'Mẫu này chưa có tập tri thức nào.'
}

function KnowledgeSetSection({ templateId, onNotice, onTemplateNotFound }: KnowledgeSetSectionProps) {
  const [searchParams, setSearchParams] = useSearchParams()
  const q = searchParams.get('q') ?? ''
  const page = parsePage(searchParams.get('page'))

  const [searchText, setSearchText] = useState(q)
  const [lastQ, setLastQ] = useState(q)
  const [result, setResult] = useState<PagedModelKnowledgeSetResponse>()
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [creating, setCreating] = useState(false)
  const [editing, setEditing] = useState<KnowledgeSetResponse>()
  const [deleting, setDeleting] = useState<KnowledgeSetResponse>()

  if (q !== lastQ) {
    setLastQ(q)
    setSearchText(q)
  }

  function goToPage(target: number) {
    setSearchParams((params) => withPage(params, target))
  }

  function reload(message: string) {
    onNotice({ severity: 'success', message })
    setReloadCount((count) => count + 1)
  }

  useEffect(() => {
    if (searchText === q) {
      return
    }
    const timer = setTimeout(() => setSearchParams(searchText ? { q: searchText } : {}, { replace: true }), SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [searchText, q, setSearchParams])

  const request = JSON.stringify([templateId, q, page, reloadCount])
  const loading = loadedRequest !== request

  useEffect(() => {
    let stale = false
    searchKnowledgeSets({ path: { templateId }, query: { q: q || undefined, page } }).then((response) => {
      if (stale) {
        return
      }
      setLoadedRequest(request)
      if (response.error?.code === 'TEMPLATE_NOT_FOUND') {
        onTemplateNotFound()
        return
      }
      if (response.error !== undefined) {
        console.error(response)
        setFailed(true)
        onNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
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
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- the parent's callbacks are new on every render
  }, [templateId, q, page, request, setSearchParams])

  function handleCreated() {
    setCreating(false)
    setSearchParams({})
    reload('Đã tạo tập tri thức.')
  }

  function handleCreateTemplateNotFound() {
    setCreating(false)
    onTemplateNotFound()
  }

  function handleEdited() {
    setEditing(undefined)
    reload('Đã lưu thay đổi.')
  }

  function handleEditNotFound() {
    setEditing(undefined)
    onNotice({ severity: 'error', message: 'Tập tri thức không còn tồn tại.' })
    setReloadCount((count) => count + 1)
  }

  function handleDeleted() {
    setDeleting(undefined)
    reload('Đã xoá tập tri thức.')
  }

  const sets = result?.content ?? []
  const totalPages = result?.page.totalPages ?? 0

  return (
    <Stack spacing={2} sx={{ pt: 2 }}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h6" component="h2">Tập tri thức</Typography>
        <Button variant="contained" startIcon={<AddOutlined />} onClick={() => setCreating(true)}>Tạo tập</Button>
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
      {result && sets.length === 0 && <Typography color="text.secondary">{emptyMessage(q)}</Typography>}
      {sets.length > 0 && (
        <NamedItemTable items={sets} detailPath={(set) => `/sets/${set.id}`} onEdit={setEditing} onDelete={setDeleting} />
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
        <KnowledgeSetFormDialog
          templateId={templateId}
          onClose={() => setCreating(false)}
          onSaved={handleCreated}
          onNotFound={handleCreateTemplateNotFound}
        />
      )}
      {editing && (
        <KnowledgeSetFormDialog
          set={editing}
          onClose={() => setEditing(undefined)}
          onSaved={handleEdited}
          onNotFound={handleEditNotFound}
        />
      )}
      {deleting && (
        <KnowledgeSetDeleteDialog set={deleting} onClose={() => setDeleting(undefined)} onDeleted={handleDeleted} />
      )}
    </Stack>
  )
}

export default KnowledgeSetSection
