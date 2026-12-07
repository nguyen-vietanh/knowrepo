import { ThemeProvider } from '@mui/material/styles'
import { render, screen, type RenderResult } from '@testing-library/react'
import { MemoryRouter, useLocation } from 'react-router-dom'
import App from '../App'
import theme from '../theme'

function LocationProbe() {
  const location = useLocation()
  return <output data-testid="location">{location.pathname + location.search}</output>
}

export function renderApp(path: string): RenderResult {
  return render(
    <ThemeProvider theme={theme}>
      <MemoryRouter initialEntries={[path]}>
        <App />
        <LocationProbe />
      </MemoryRouter>
    </ThemeProvider>,
  )
}

export function currentLocation(): string {
  return screen.getByTestId('location').textContent ?? ''
}
