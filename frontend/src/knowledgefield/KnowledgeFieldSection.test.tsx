import { ThemeProvider } from '@mui/material/styles'
import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import {
  createKnowledgeField,
  deleteKnowledgeField,
  getContentTemplate,
  getKnowledgeSet,
  listKnowledgeFields,
  listKnowledgeRecords,
  updateKnowledgeField,
} from '../api/generated'
import KnowledgeSetDetailPage from '../knowledgeset/KnowledgeSetDetailPage'
import { aField, aRecordPage, aSet, fail, networkFailure, ok } from '../testing/apiResults'
import { renderApp } from '../testing/renderApp'
import theme from '../theme'

vi.mock('../api/generated')

describe('KnowledgeFieldSection', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([])))
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(
      ok([aField(), aField({ key: 'name', label: 'Tên', type: 'TEXT', required: false })]),
    )
  })

  it('lists the fields of the set', async () => {
    renderApp('/sets/s1')

    await screen.findByRole('cell', { name: 'price' })
    expect(listKnowledgeFields).toHaveBeenCalledWith({ path: { setId: 's1' } })
    const [, first, second] = screen.getAllByRole('row')
    expect(first).toHaveTextContent(/price.*Giá \(VNĐ\).*Số.*Có/)
    expect(second).toHaveTextContent(/name.*Tên.*Văn bản/)
    expect(within(second).queryByText('Có')).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sửa price' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Xoá price' })).toBeInTheDocument()
    const fieldsHeading = screen.getByRole('heading', { level: 2, name: 'Trường dữ liệu' })
    const recordsHeading = screen.getByRole('heading', { level: 2, name: 'Bản ghi' })
    expect(fieldsHeading.compareDocumentPosition(recordsHeading) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it('shows the empty state', async () => {
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([]))

    renderApp('/sets/s1')

    expect(await screen.findByText('Tập này chưa có trường dữ liệu nào.')).toBeInTheDocument()
  })

  it('retries after a failure', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(listKnowledgeFields).mockResolvedValueOnce(networkFailure()).mockResolvedValueOnce(ok([aField()]))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Thử lại' }))

    expect(await screen.findByRole('cell', { name: 'price' })).toBeInTheDocument()
    expect(listKnowledgeFields).toHaveBeenCalledTimes(2)
  })

  it('shows the set not found state when the set is gone', async () => {
    vi.mocked(listKnowledgeFields).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))

    renderApp('/sets/s1')

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
  })

  it('ignores the fields of a previous set', async () => {
    let resolveFirst: (value: unknown) => void = () => {}
    vi.mocked(getKnowledgeSet).mockImplementation(
      (options) => Promise.resolve(ok(aSet({ id: options.path.id }))) as never,
    )
    vi.mocked(listKnowledgeFields).mockImplementation((options) => (options.path.setId === 's1'
      ? new Promise((resolve) => { resolveFirst = resolve })
      : Promise.resolve(ok([aField({ key: 'new' })]))) as never)
    render(
      <ThemeProvider theme={theme}>
        <MemoryRouter initialEntries={['/sets/s1']}>
          <Routes>
            <Route path="sets/:id" element={<KnowledgeSetDetailPage />} />
          </Routes>
          <Link to="/sets/s2">khác</Link>
        </MemoryRouter>
      </ThemeProvider>,
    )
    await screen.findByRole('heading', { level: 2, name: 'Trường dữ liệu' })

    await userEvent.click(screen.getByRole('link', { name: 'khác' }))
    expect(await screen.findByRole('cell', { name: 'new' })).toBeInTheDocument()
    await act(async () => resolveFirst(ok([aField({ key: 'old' })])))

    expect(screen.queryByRole('cell', { name: 'old' })).not.toBeInTheDocument()
  })

  it('adds a field and reloads', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(ok(aField()))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Thêm trường' }))
    await userEvent.type(screen.getByRole('textbox', { name: 'Key' }), 'price')
    await userEvent.type(screen.getByRole('textbox', { name: 'Tên hiển thị' }), 'Giá')
    await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))

    expect(await screen.findByText('Đã thêm trường dữ liệu.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeFields).toHaveBeenCalledTimes(2))
  })

  it('edits a field and reloads', async () => {
    vi.mocked(updateKnowledgeField).mockResolvedValue(ok(aField()))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Sửa price' }))
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByText('Đã lưu thay đổi.')).toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeFields).toHaveBeenCalledTimes(2))
  })

  it('reloads when the edited field is gone', async () => {
    vi.mocked(updateKnowledgeField).mockResolvedValue(fail({ code: 'FIELD_NOT_FOUND', errors: [] }))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Sửa price' }))
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByText('Trường dữ liệu không còn tồn tại.')).toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeFields).toHaveBeenCalledTimes(2))
  })

  it('shows the set not found state when saving to a deleted set', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Thêm trường' }))
    await userEvent.type(screen.getByRole('textbox', { name: 'Key' }), 'price')
    await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('deletes a field and reloads', async () => {
    vi.mocked(deleteKnowledgeField).mockResolvedValue(ok(undefined))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Xoá price' }))
    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(deleteKnowledgeField).toHaveBeenCalledWith({ path: { setId: 's1', key: 'price' } })
    expect(await screen.findByText('Đã xoá trường dữ liệu.')).toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeFields).toHaveBeenCalledTimes(2))
  })
})
