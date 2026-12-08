import EditOutlined from '@mui/icons-material/EditOutlined'
import { Alert, Box, Button, LinearProgress, Paper, Stack, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { getContentTemplate, type KnowledgeFieldResponse } from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import type { Notice } from '../layout/NoticeSnackbar'

type ContentTemplateSectionProps = {
  setId: string
  fields?: KnowledgeFieldResponse[]
  onNotice: (notice: Notice) => void
  onSetNotFound: () => void
}

function ContentTemplateText({ contentTemplate }: { contentTemplate: string | null }) {
  if (contentTemplate === null) {
    return <Typography color="text.secondary">Tập này chưa có template nội dung.</Typography>
  }
  return (
    <Paper
      variant="outlined"
      sx={{ p: 2, fontFamily: 'monospace', whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}
    >
      {contentTemplate}
    </Paper>
  )
}

function ContentTemplateSection({ setId, onNotice, onSetNotFound }: ContentTemplateSectionProps) {
  const [contentTemplate, setContentTemplate] = useState<string | null>()
  const [loadedRequest, setLoadedRequest] = useState<string>()
  const [failed, setFailed] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)

  const request = JSON.stringify([setId, reloadCount])
  const loading = loadedRequest !== request

  useEffect(() => {
    let stale = false
    getContentTemplate({ path: { setId } }).then((response) => {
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
        setContentTemplate(undefined)
        onNotice({ severity: 'error', message: GENERIC_ERROR_MESSAGE })
        return
      }
      setFailed(false)
      setContentTemplate(response.data.contentTemplate)
    })
    return () => {
      stale = true
    }
    // oxlint-disable-next-line react-hooks/exhaustive-deps -- the parent's callbacks are new on every render
  }, [setId, request])

  return (
    <Stack spacing={2} sx={{ pt: 2 }}>
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h6" component="h2">Template nội dung</Typography>
        <Button
          startIcon={<EditOutlined />}
          aria-label="Sửa template nội dung"
          disabled={loading || contentTemplate === undefined}
        >
          Sửa
        </Button>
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
      {contentTemplate !== undefined && <ContentTemplateText contentTemplate={contentTemplate} />}
    </Stack>
  )
}

export default ContentTemplateSection
