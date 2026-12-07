import ArrowBack from '@mui/icons-material/ArrowBack'
import DeleteOutlined from '@mui/icons-material/DeleteOutlined'
import EditOutlined from '@mui/icons-material/EditOutlined'
import { Alert, Box, Button, CircularProgress, Link, Stack, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { Link as RouterLink, useNavigate, useParams } from 'react-router-dom'
import { getKnowledgeTemplate, type KnowledgeTemplateResponse } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { formatDateTime } from '../format/formatDateTime'
import KnowledgeSetSection from '../knowledgeset/KnowledgeSetSection'
import NoticeSnackbar, { type Notice } from '../layout/NoticeSnackbar'
import KnowledgeTemplateDeleteDialog from './KnowledgeTemplateDeleteDialog'
import KnowledgeTemplateFormDialog from './KnowledgeTemplateFormDialog'

type KnowledgeTemplateDetailsProps = {
  template: KnowledgeTemplateResponse
  onEdit: () => void
  onDelete: () => void
  onNotice: (notice: Notice) => void
  onTemplateNotFound: () => void
}

function KnowledgeTemplateDetails({ template, onEdit, onDelete, onNotice, onTemplateNotFound }: KnowledgeTemplateDetailsProps) {
  return (
    <Stack spacing={2}>
      <Link component={RouterLink} to="/templates" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
        <ArrowBack fontSize="small" />
        Mẫu tri thức
      </Link>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
        <Typography variant="h4" component="h1" sx={{ flexGrow: 1 }}>{template.name}</Typography>
        <Button startIcon={<EditOutlined />} onClick={onEdit}>Sửa</Button>
        <Button color="error" startIcon={<DeleteOutlined />} onClick={onDelete}>Xoá</Button>
      </Stack>
      {template.description && <Typography sx={{ whiteSpace: 'pre-line' }}>{template.description}</Typography>}
      <Typography variant="body2" color="text.secondary">
        {`Tạo: ${formatDateTime(template.createdAt)} · Cập nhật: ${formatDateTime(template.updatedAt)}`}
      </Typography>
      <KnowledgeSetSection
        key={template.id}
        templateId={template.id}
        onNotice={onNotice}
        onTemplateNotFound={onTemplateNotFound}
      />
    </Stack>
  )
}

function TemplateNotFound() {
  return (
    <Stack spacing={2}>
      <Typography>Không tìm thấy mẫu tri thức.</Typography>
      <Link component={RouterLink} to="/templates">Về danh sách mẫu</Link>
    </Stack>
  )
}

function KnowledgeTemplateDetailPage() {
  const { id = '' } = useParams()
  const navigate = useNavigate()
  const [template, setTemplate] = useState<KnowledgeTemplateResponse>()
  const [notFound, setNotFound] = useState(false)
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [notice, setNotice] = useState<Notice>()
  const [editing, setEditing] = useState(false)
  const [deleting, setDeleting] = useState(false)

  const request = JSON.stringify([id, reloadCount])
  const loading = loadedRequest !== request

  useEffect(() => {
    let stale = false
    getKnowledgeTemplate({ path: { id } }).then((response) => {
      if (stale) {
        return
      }
      setLoadedRequest(request)
      setTemplate(response.data)
      setNotFound(response.error?.code === 'TEMPLATE_NOT_FOUND')
      const unexpected = response.error !== undefined && response.error.code !== 'TEMPLATE_NOT_FOUND'
      setFailed(unexpected)
      if (unexpected) {
        console.error(response)
        setNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
      }
    })
    return () => {
      stale = true
    }
  }, [id, request])

  function handleSaved(saved: KnowledgeTemplateResponse) {
    setEditing(false)
    setTemplate(saved)
    setNotice({ severity: 'success', message: 'Đã lưu thay đổi.' })
  }

  function handleEditNotFound() {
    setEditing(false)
    setNotFound(true)
  }

  function renderContent() {
    if (loading) {
      return <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress /></Box>
    }
    if (notFound) {
      return <TemplateNotFound />
    }
    if (failed || !template) {
      return (
        <Alert
          severity="error"
          action={<Button color="inherit" size="small" onClick={() => setReloadCount((count) => count + 1)}>Thử lại</Button>}
        >
          {GENERIC_ERROR_MESSAGE}
        </Alert>
      )
    }
    return (
      <KnowledgeTemplateDetails
        template={template}
        onEdit={() => setEditing(true)}
        onDelete={() => setDeleting(true)}
        onNotice={setNotice}
        onTemplateNotFound={() => setNotFound(true)}
      />
    )
  }

  return (
    <>
      {renderContent()}
      {editing && template && (
        <KnowledgeTemplateFormDialog
          template={template}
          onClose={() => setEditing(false)}
          onSaved={handleSaved}
          onNotFound={handleEditNotFound}
        />
      )}
      {deleting && template && (
        <KnowledgeTemplateDeleteDialog
          template={template}
          onClose={() => setDeleting(false)}
          onDeleted={() => navigate('/templates')}
        />
      )}
      <NoticeSnackbar notice={notice} onClose={() => setNotice(undefined)} />
    </>
  )
}

export default KnowledgeTemplateDetailPage
