import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { currentLocation, renderApp } from './testing/renderApp'

describe('App', () => {
  it('redirects the root path to the template list', () => {
    renderApp('/')

    expect(currentLocation()).toBe('/templates')
  })

  it('shows the not found page for an unknown path', () => {
    renderApp('/nope')

    expect(screen.getByRole('heading', { name: 'Không tìm thấy trang' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Về danh sách mẫu' })).toHaveAttribute('href', '/templates')
  })

  it('switches between light and dark mode', async () => {
    renderApp('/nope')

    await userEvent.click(screen.getByRole('button', { name: 'Chuyển sang giao diện tối' }))

    expect(screen.getByRole('button', { name: 'Chuyển sang giao diện sáng' })).toBeInTheDocument()
  })
})
