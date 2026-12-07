import DarkModeOutlined from '@mui/icons-material/DarkModeOutlined'
import LightModeOutlined from '@mui/icons-material/LightModeOutlined'
import { AppBar, Container, IconButton, Link, Toolbar } from '@mui/material'
import { useColorScheme } from '@mui/material/styles'
import { Outlet, Link as RouterLink } from 'react-router-dom'

function AppLayout() {
  const { mode, systemMode, setMode } = useColorScheme()
  const resolvedMode = mode === 'system' ? systemMode : mode
  const isDark = resolvedMode === 'dark'

  return (
    <>
      <AppBar position="static">
        <Toolbar>
          <Link component={RouterLink} to="/templates" color="inherit" underline="none" variant="h6" sx={{ flexGrow: 1 }}>
            KnowRepo
          </Link>
          <IconButton
            color="inherit"
            aria-label={isDark ? 'Chuyển sang giao diện sáng' : 'Chuyển sang giao diện tối'}
            onClick={() => setMode(isDark ? 'light' : 'dark')}
          >
            {isDark ? <LightModeOutlined /> : <DarkModeOutlined />}
          </IconButton>
        </Toolbar>
      </AppBar>
      <Container sx={{ py: 3 }}>
        <Outlet />
      </Container>
    </>
  )
}

export default AppLayout
