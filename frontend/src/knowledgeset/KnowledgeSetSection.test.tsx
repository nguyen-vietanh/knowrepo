import { ThemeProvider } from '@mui/material/styles'
import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import {
  createKnowledgeSet,
  deleteKnowledgeSet,
  getContentTemplate,
  getKnowledgeSet,
  getKnowledgeTemplate,
  listKnowledgeFields,
  listKnowledgeRecords,
  searchKnowledgeSets,
  updateKnowledgeSet,
} from '../api/generated'
import KnowledgeTemplateDetailPage from '../knowledgetemplate/KnowledgeTemplateDetailPage'
import { aPage, aRecordPage, aSet, aTemplate, fail, ok } from '../testing/apiResults'
import { currentLocation, renderApp } from '../testing/renderApp'
import theme from '../theme'

vi.mock('../api/generated')

describe('KnowledgeSetSection', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([])))
    vi.mocked(getKnowledgeTemplate).mockResolvedValue(ok(aTemplate()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([]))
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([aSet()])))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('lists the sets of the template', async () => {
    renderApp('/templates/t1')
    await screen.findByRole('heading', { level: 1, name: 'Sản phẩm' })

    expect(await screen.findByRole('cell', { name: 'Điện thoại' })).toBeInTheDocument()
    expect(searchKnowledgeSets).toHaveBeenCalledWith({ path: { templateId: 't1' }, query: { q: undefined, page: 0 } })
  })

  it('shows the empty state', async () => {
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([])))

    renderApp('/templates/t1')

    expect(await screen.findByText('Mẫu này chưa có tập tri thức nào.')).toBeInTheDocument()
  })

  it('shows the no-match state', async () => {
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([])))

    renderApp('/templates/t1?q=xyz')

    expect(await screen.findByText('Không có tập nào khớp với “xyz”.')).toBeInTheDocument()
  })

  it('writes the search to the URL after typing stops', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
    renderApp('/templates/t1')

    await user.type(await screen.findByRole('textbox', { name: 'Tìm theo tên' }), 'dien')
    await act(() => vi.advanceTimersByTimeAsync(300))

    expect(currentLocation()).toBe('/templates/t1?q=dien')
    await waitFor(() => expect(searchKnowledgeSets).toHaveBeenLastCalledWith({
      path: { templateId: 't1' },
      query: { q: 'dien', page: 0 },
    }))
  })

  it('goes to the second page', async () => {
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([aSet()], { totalPages: 2, totalElements: 21 })))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('button', { name: 'Go to page 2' }))

    expect(currentLocation()).toBe('/templates/t1?page=1')
    await waitFor(() => expect(searchKnowledgeSets).toHaveBeenLastCalledWith({
      path: { templateId: 't1' },
      query: { q: undefined, page: 1 },
    }))
  })

  it('moves back to the last page when the page is past the end', async () => {
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([], { number: 5, totalPages: 1, totalElements: 1 })))

    renderApp('/templates/t1?page=5')

    await waitFor(() => expect(currentLocation()).toBe('/templates/t1'))
  })

  it('opens the set page from a row', async () => {
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('link', { name: 'Điện thoại' }))

    expect(currentLocation()).toBe('/sets/s1')
  })

  it('creates a set and clears the search', async () => {
    vi.mocked(createKnowledgeSet).mockResolvedValue(ok(aSet()))
    renderApp('/templates/t1?q=x')

    await userEvent.click(await screen.findByRole('button', { name: 'Tạo tập' }))
    await userEvent.type(screen.getByRole('textbox', { name: 'Tên' }), 'Điện thoại')
    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(createKnowledgeSet).toHaveBeenCalledWith({
      path: { templateId: 't1' },
      body: { name: 'Điện thoại', description: '' },
    })
    expect(await screen.findByText('Đã tạo tập tri thức.')).toBeInTheDocument()
    await waitFor(() => expect(currentLocation()).toBe('/templates/t1'))
    expect(screen.getByRole('textbox', { name: 'Tìm theo tên' })).toHaveValue('')
  })

  it('shows the template not found state when creating in a deleted template', async () => {
    vi.mocked(createKnowledgeSet).mockResolvedValue(fail({ code: 'TEMPLATE_NOT_FOUND', errors: [] }))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('button', { name: 'Tạo tập' }))
    await userEvent.type(screen.getByRole('textbox', { name: 'Tên' }), 'Điện thoại')
    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(await screen.findByText('Không tìm thấy mẫu tri thức.')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('shows the template not found state when listing fails with TEMPLATE_NOT_FOUND', async () => {
    vi.mocked(searchKnowledgeSets).mockResolvedValue(fail({ code: 'TEMPLATE_NOT_FOUND', errors: [] }))

    renderApp('/templates/t1')

    expect(await screen.findByText('Không tìm thấy mẫu tri thức.')).toBeInTheDocument()
  })

  it('reports a set deleted elsewhere while editing', async () => {
    vi.mocked(updateKnowledgeSet).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('button', { name: 'Sửa Điện thoại' }))
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByText('Tập tri thức không còn tồn tại.')).toBeInTheDocument()
    await waitFor(() => expect(searchKnowledgeSets).toHaveBeenCalledTimes(2))
  })

  it('deletes a set', async () => {
    vi.mocked(deleteKnowledgeSet).mockResolvedValue(ok({}))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('button', { name: 'Xoá Điện thoại' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Xoá' }))

    expect(deleteKnowledgeSet).toHaveBeenCalledWith({ path: { id: 's1' } })
    expect(await screen.findByText('Đã xoá tập tri thức.')).toBeInTheDocument()
    await waitFor(() => expect(searchKnowledgeSets).toHaveBeenCalledTimes(2))
  })

  it('shows only the new template\'s sets after switching templates', async () => {
    let resolveFirst: (value: unknown) => void = () => {}
    vi.mocked(getKnowledgeTemplate).mockImplementation(
      (options) => Promise.resolve(ok(aTemplate({ id: options.path.id }))) as never,
    )
    vi.mocked(searchKnowledgeSets).mockImplementation((options) => (options.path.templateId === 't1'
      ? new Promise((resolve) => { resolveFirst = resolve })
      : Promise.resolve(ok(aPage([aSet({ id: 's2', templateId: 't2', name: 'Máy tính' })])))) as never)
    render(
      <ThemeProvider theme={theme}>
        <MemoryRouter initialEntries={['/templates/t1?q=dien']}>
          <Routes>
            <Route path="templates/:id" element={<KnowledgeTemplateDetailPage />} />
          </Routes>
          <Link to="/templates/t2">khác</Link>
        </MemoryRouter>
      </ThemeProvider>,
    )
    expect(await screen.findByRole('textbox', { name: 'Tìm theo tên' })).toHaveValue('dien')

    await userEvent.click(screen.getByRole('link', { name: 'khác' }))
    expect(await screen.findByRole('cell', { name: 'Máy tính' })).toBeInTheDocument()
    await act(async () => resolveFirst(ok(aPage([aSet()]))))

    expect(screen.queryByRole('cell', { name: 'Điện thoại' })).not.toBeInTheDocument()
    expect(screen.getByRole('textbox', { name: 'Tìm theo tên' })).toHaveValue('')
  })

  it('keeps the template edit button working when sets are listed', async () => {
    renderApp('/templates/t1')
    await screen.findByRole('cell', { name: 'Điện thoại' })

    await userEvent.click(screen.getByRole('button', { name: 'Sửa' }))

    expect(screen.getByRole('heading', { name: 'Sửa mẫu tri thức' })).toBeInTheDocument()
  })
})
