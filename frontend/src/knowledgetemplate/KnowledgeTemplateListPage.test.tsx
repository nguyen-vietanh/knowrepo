import { act, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  createKnowledgeTemplate,
  deleteKnowledgeTemplate,
  getKnowledgeTemplate,
  searchKnowledgeSets,
  searchKnowledgeTemplates,
} from '../api/generated'
import { aPage, aTemplate, fail, ok } from '../testing/apiResults'
import { currentLocation, renderApp } from '../testing/renderApp'

vi.mock('../api/generated')

describe('KnowledgeTemplateListPage', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([aTemplate()])))
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([])))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('lists templates from the first page', async () => {
    renderApp('/templates')

    expect(await screen.findByRole('cell', { name: 'Sản phẩm' })).toBeInTheDocument()
    expect(searchKnowledgeTemplates).toHaveBeenCalledWith({ query: { q: undefined, page: 0 } })
  })

  it('treats an invalid page in the URL as page 0', async () => {
    renderApp('/templates?page=abc')

    await screen.findByRole('cell', { name: 'Sản phẩm' })
    expect(searchKnowledgeTemplates).toHaveBeenCalledWith({ query: { q: undefined, page: 0 } })
  })

  it('shows the empty state when there are no templates', async () => {
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([])))

    renderApp('/templates')

    expect(await screen.findByText('Chưa có mẫu tri thức nào.')).toBeInTheDocument()
  })

  it('shows the no-match state when a search finds nothing', async () => {
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([])))

    renderApp('/templates?q=xyz')

    expect(await screen.findByText('Không có mẫu nào khớp với “xyz”.')).toBeInTheDocument()
  })

  it('writes the search to the URL after typing stops and resets the page', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
    renderApp('/templates?page=2')

    await user.type(screen.getByRole('textbox', { name: 'Tìm theo tên' }), 'san')
    await act(() => vi.advanceTimersByTimeAsync(300))

    expect(currentLocation()).toBe('/templates?q=san')
    await waitFor(() => expect(searchKnowledgeTemplates).toHaveBeenLastCalledWith({ query: { q: 'san', page: 0 } }))
  })

  it('ignores a response that arrives after a newer request', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
    let resolveFirst: (value: unknown) => void = () => {}
    vi.mocked(searchKnowledgeTemplates)
      .mockReturnValueOnce(new Promise((resolve) => { resolveFirst = resolve }) as never)
      .mockResolvedValueOnce(ok(aPage([aTemplate({ name: 'Mới' })])))
    renderApp('/templates')

    await user.type(screen.getByRole('textbox', { name: 'Tìm theo tên' }), 'moi')
    await act(() => vi.advanceTimersByTimeAsync(300))
    await screen.findByRole('cell', { name: 'Mới' })
    await act(async () => resolveFirst(ok(aPage([aTemplate({ name: 'Cũ' })]))))

    expect(screen.queryByRole('cell', { name: 'Cũ' })).not.toBeInTheDocument()
    expect(screen.getByRole('cell', { name: 'Mới' })).toBeInTheDocument()
  })

  it('goes to the second page with a 0-based page in the URL', async () => {
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([aTemplate()], { totalPages: 3, totalElements: 60 })))
    renderApp('/templates')

    await userEvent.click(await screen.findByRole('button', { name: 'Go to page 2' }))

    expect(currentLocation()).toBe('/templates?page=1')
    await waitFor(() => expect(searchKnowledgeTemplates).toHaveBeenLastCalledWith({ query: { q: undefined, page: 1 } }))
  })

  it('moves to the last page when the current page is past the end', async () => {
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([], { number: 3, totalPages: 2, totalElements: 30 })))

    renderApp('/templates?page=3')

    await waitFor(() => expect(currentLocation()).toBe('/templates?page=1'))
  })

  it('opens the detail page when a row is clicked', async () => {
    vi.mocked(getKnowledgeTemplate).mockResolvedValue(ok(aTemplate()))
    renderApp('/templates')

    await userEvent.click(await screen.findByRole('cell', { name: 'Sản phẩm' }))

    expect(currentLocation()).toBe('/templates/t1')
  })

  it('creates a template and returns to the first page', async () => {
    vi.mocked(createKnowledgeTemplate).mockResolvedValue(ok(aTemplate()))
    renderApp('/templates?q=abc&page=1')

    await userEvent.click(await screen.findByRole('button', { name: 'Tạo mẫu' }))
    await userEvent.type(screen.getByRole('textbox', { name: 'Tên' }), 'Sản phẩm')
    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(await screen.findByText('Đã tạo mẫu tri thức.')).toBeInTheDocument()
    await waitFor(() => expect(currentLocation()).toBe('/templates'))
    expect(screen.getByRole('textbox', { name: 'Tìm theo tên' })).toHaveValue('')
  })

  it('reloads the current page after deleting a row', async () => {
    vi.mocked(deleteKnowledgeTemplate).mockResolvedValue(ok({}))
    renderApp('/templates')

    await userEvent.click(await screen.findByRole('button', { name: 'Xoá Sản phẩm' }))
    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(await screen.findByText('Đã xoá mẫu tri thức.')).toBeInTheDocument()
    expect(searchKnowledgeTemplates).toHaveBeenCalledTimes(2)
  })

  it('shows a retry button when loading fails', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(searchKnowledgeTemplates)
      .mockResolvedValueOnce(fail({ code: 'INTERNAL_ERROR', errors: [] }))
      .mockResolvedValueOnce(ok(aPage([aTemplate()])))
    renderApp('/templates')

    await userEvent.click(await screen.findByRole('button', { name: 'Thử lại' }))

    expect(await screen.findByRole('cell', { name: 'Sản phẩm' })).toBeInTheDocument()
  })

  it('links each template name to its detail page', async () => {
    renderApp('/templates')

    expect(await screen.findByRole('link', { name: 'Sản phẩm' })).toHaveAttribute('href', '/templates/t1')
  })
})
