import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { searchKnowledgeTemplates } from './api/generated'
import { aPage, ok } from './testing/apiResults'
import { currentLocation, renderApp } from './testing/renderApp'

vi.mock('./api/generated')

describe('App', () => {
  beforeEach(() => {
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([])))
  })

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
