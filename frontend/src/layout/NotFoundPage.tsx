import { Link, Stack, Typography } from '@mui/material'
import { Link as RouterLink } from 'react-router-dom'

function NotFoundPage() {
  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        Không tìm thấy trang
      </Typography>
      <Link component={RouterLink} to="/templates">
        Về danh sách mẫu
      </Link>
    </Stack>
  )
}

export default NotFoundPage
