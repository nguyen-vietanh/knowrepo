import ArrowBack from '@mui/icons-material/ArrowBack'
import DeleteOutlined from '@mui/icons-material/DeleteOutlined'
import EditOutlined from '@mui/icons-material/EditOutlined'
import { Alert, Box, Button, CircularProgress, Link, Stack, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { Link as RouterLink, useNavigate, useParams } from 'react-router-dom'
import { getKnowledgeSet, type KnowledgeFieldResponse, type KnowledgeSetResponse } from '../api/generated'
import ContentTemplateSection from '../contenttemplate/ContentTemplateSection'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { formatDateTime } from '../format/formatDateTime'
import KnowledgeFieldSection from '../knowledgefield/KnowledgeFieldSection'
import KnowledgeRecordSection from '../knowledgerecord/KnowledgeRecordSection'
import NoticeSnackbar, { type Notice } from '../layout/NoticeSnackbar'
import KnowledgeSetDeleteDialog from './KnowledgeSetDeleteDialog'
import KnowledgeSetFormDialog from './KnowledgeSetFormDialog'

type KnowledgeSetDetailsProps = {
  set: KnowledgeSetResponse
  onEdit: () => void
  onDelete: () => void
  onNotice: (notice: Notice) => void
  onSetNotFound: () => void
}

function KnowledgeSetDetails({ set, onEdit, onDelete, onNotice, onSetNotFound }: KnowledgeSetDetailsProps) {
  const [fields, setFields] = useState<KnowledgeFieldResponse[]>()
  const [contentTemplate, setContentTemplate] = useState<string | null>()

  return (
    <Stack spacing={2}>
      <Link
        component={RouterLink}
        to={`/templates/${set.templateId}`}
        sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}
      >
        <ArrowBack fontSize="small" />
        Mẫu tri thức
      </Link>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
        <Typography variant="h4" component="h1" sx={{ flexGrow: 1 }}>{set.name}</Typography>
        <Button startIcon={<EditOutlined />} onClick={onEdit}>Sửa</Button>
        <Button color="error" startIcon={<DeleteOutlined />} onClick={onDelete}>Xoá</Button>
      </Stack>
      {set.description && <Typography sx={{ whiteSpace: 'pre-line' }}>{set.description}</Typography>}
      <Typography variant="body2" color="text.secondary">
        {`Tạo: ${formatDateTime(set.createdAt)} · Cập nhật: ${formatDateTime(set.updatedAt)}`}
      </Typography>
      <KnowledgeFieldSection
        setId={set.id}
        onFieldsLoaded={setFields}
        onNotice={onNotice}
        onSetNotFound={onSetNotFound}
      />
      <ContentTemplateSection
        setId={set.id}
        fields={fields}
        onNotice={onNotice}
        onSetNotFound={onSetNotFound}
        onContentTemplateChange={setContentTemplate}
      />
      <KnowledgeRecordSection
        setId={set.id}
        fields={fields}
        contentTemplate={contentTemplate}
        onNotice={onNotice}
        onSetNotFound={onSetNotFound}
      />
    </Stack>
  )
}

function SetNotFound() {
  return (
    <Stack spacing={2}>
      <Typography>Không tìm thấy tập tri thức.</Typography>
      <Link component={RouterLink} to="/templates">Về danh sách mẫu</Link>
    </Stack>
  )
}

function KnowledgeSetDetailPage() {
  const { id = '' } = useParams()
  const navigate = useNavigate()
  const [set, setSet] = useState<KnowledgeSetResponse>()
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
    getKnowledgeSet({ path: { id } }).then((response) => {
      if (stale) {
        return
      }
      setLoadedRequest(request)
      setSet(response.data)
      setNotFound(response.error?.code === 'SET_NOT_FOUND')
      const unexpected = response.error !== undefined && response.error.code !== 'SET_NOT_FOUND'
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

  function handleSaved(saved: KnowledgeSetResponse) {
    setEditing(false)
    setSet(saved)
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
      return <SetNotFound />
    }
    if (failed || !set) {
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
      <KnowledgeSetDetails
        set={set}
        onEdit={() => setEditing(true)}
        onDelete={() => setDeleting(true)}
        onNotice={setNotice}
        onSetNotFound={() => setNotFound(true)}
      />
    )
  }

  return (
    <>
      {renderContent()}
      {editing && set && (
        <KnowledgeSetFormDialog
          set={set}
          onClose={() => setEditing(false)}
          onSaved={handleSaved}
          onNotFound={handleEditNotFound}
        />
      )}
      {deleting && set && (
        <KnowledgeSetDeleteDialog
          set={set}
          onClose={() => setDeleting(false)}
          onDeleted={() => navigate(`/templates/${set.templateId}`)}
        />
      )}
      <NoticeSnackbar notice={notice} onClose={() => setNotice(undefined)} />
    </>
  )
}

export default KnowledgeSetDetailPage
