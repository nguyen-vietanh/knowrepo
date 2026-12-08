import { ThemeProvider } from '@mui/material/styles'
import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { createKnowledgeField, getContentTemplate, getKnowledgeSet, listKnowledgeFields, listKnowledgeRecords } from '../api/generated'
import KnowledgeSetDetailPage from '../knowledgeset/KnowledgeSetDetailPage'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { aField, aRecord, aRecordPage, aSet, fail, networkFailure, ok } from '../testing/apiResults'
import { renderApp } from '../testing/renderApp'
import theme from '../theme'

vi.mock('../api/generated')

// The set page loads the set, then its fields, then its records: slower than one request when the suite runs in parallel.
const LOAD_TIMEOUT = { timeout: 5_000 }

const nameField = aField({ key: 'name', label: 'Tên', type: 'TEXT' })
const priceField = aField({ key: 'price', label: 'Giá', type: 'NUMBER' })

async function findRecordRows() {
  const table = await screen.findByRole('table', { name: 'Bản ghi' }, LOAD_TIMEOUT)
  return within(table).getAllByRole('row').slice(1)
}

describe('KnowledgeRecordSection', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([nameField, priceField]))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([aRecord()])))
  })

  it('shows a column per field and the embedding status', async () => {
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([
      aRecord({ values: { name: 'Phone X', price: 12000000 } }),
      aRecord({ id: 'r2', values: { name: 'Phone Y' }, embedding: { status: 'DONE', error: null } }),
    ])))
    renderApp('/sets/s1')

    const table = await screen.findByRole('table', { name: 'Bản ghi' }, LOAD_TIMEOUT)
    const [header, first, second] = within(table).getAllByRole('row')
    expect(header).toHaveTextContent(/Tên.*Giá.*Embedding/)
    expect(first).toHaveTextContent(/Phone X.*12\.000\.000.*Đang chờ/)
    expect(second).toHaveTextContent(/Phone Y.*Xong/)
    expect(within(first).getByRole('button', { name: 'Sửa bản ghi' })).toBeInTheDocument()
    expect(within(first).getByRole('button', { name: 'Xoá bản ghi' })).toBeInTheDocument()
    expect(listKnowledgeRecords).toHaveBeenCalledWith({ path: { setId: 's1' } })
  })

  it('shows the embedding error on hover', async () => {
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([
      aRecord({ embedding: { status: 'FAILED', error: 'Qdrant down' } }),
    ])))
    renderApp('/sets/s1')

    await userEvent.hover(await screen.findByText('Lỗi', {}, LOAD_TIMEOUT))

    expect(await screen.findByRole('tooltip')).toHaveTextContent('Qdrant down')
  })

  it('shows the empty state', async () => {
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([])))
    renderApp('/sets/s1')

    expect(await screen.findByText('Tập này chưa có bản ghi nào.', {}, LOAD_TIMEOUT)).toBeInTheDocument()
  })

  it('asks for fields first', async () => {
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([]))
    renderApp('/sets/s1')

    expect(await screen.findByText('Hãy thêm trường dữ liệu trước khi nhập bản ghi.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Thêm bản ghi' })).toBeDisabled()
    expect(listKnowledgeRecords).not.toHaveBeenCalled()
  })

  it('retries after a failure', async () => {
    vi.mocked(listKnowledgeRecords)
      .mockResolvedValueOnce(networkFailure())
      .mockResolvedValueOnce(ok(aRecordPage([aRecord()])))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Thử lại' }, LOAD_TIMEOUT))

    expect(await findRecordRows()).toHaveLength(1)
  })

  it('shows not found when the set is gone', async () => {
    vi.mocked(listKnowledgeRecords).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderApp('/sets/s1')

    expect(await screen.findByText('Không tìm thấy tập tri thức.', {}, LOAD_TIMEOUT)).toBeInTheDocument()
  })

  it('ignores records of the previous set', async () => {
    let resolveFirst: (value: unknown) => void = () => {}
    vi.mocked(getKnowledgeSet).mockImplementation(
      (options) => Promise.resolve(ok(aSet({ id: options.path.id }))) as never,
    )
    vi.mocked(listKnowledgeRecords).mockImplementation((options) => (options.path.setId === 's1'
      ? new Promise((resolve) => { resolveFirst = resolve })
      : Promise.resolve(ok(aRecordPage([aRecord({ id: 'r2', values: { name: 'new' } })])))) as never)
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
    await waitFor(() => expect(listKnowledgeRecords).toHaveBeenCalledWith({ path: { setId: 's1' } }))

    await userEvent.click(screen.getByRole('link', { name: 'khác' }))
    expect(await screen.findByText('new', {}, LOAD_TIMEOUT)).toBeInTheDocument()
    await act(async () => resolveFirst(ok(aRecordPage([aRecord({ values: { name: 'old' } })]))))

    expect(screen.queryByText('old')).not.toBeInTheDocument()
  })

  it('reloads records when a field is added', async () => {
    const stockField = aField({ key: 'stock', label: 'Tồn kho', required: false })
    vi.mocked(listKnowledgeFields)
      .mockResolvedValueOnce(ok([nameField, priceField]))
      .mockResolvedValueOnce(ok([nameField, priceField, stockField]))
    vi.mocked(createKnowledgeField).mockResolvedValue(ok(stockField))
    renderApp('/sets/s1')
    await findRecordRows()

    await userEvent.click(screen.getByRole('button', { name: 'Thêm trường' }))
    await userEvent.type(screen.getByRole('textbox', { name: 'Key' }), 'stock')
    await userEvent.type(screen.getByRole('textbox', { name: 'Tên hiển thị' }), 'Tồn kho')
    await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))

    const table = await screen.findByRole('table', { name: 'Bản ghi' }, LOAD_TIMEOUT)
    expect(await within(table).findByRole('columnheader', { name: 'Tồn kho' })).toBeInTheDocument()
    expect(listKnowledgeRecords).toHaveBeenCalledTimes(2)
  })

  describe('load more', () => {
    const first = aRecord({ id: 'r1', values: { name: 'Phone X' } })
    const second = aRecord({ id: 'r2', values: { name: 'Phone Y' } })

    it('loads the next page', async () => {
      vi.mocked(listKnowledgeRecords)
        .mockResolvedValueOnce(ok(aRecordPage([first], 'r1')))
        .mockResolvedValueOnce(ok(aRecordPage([second])))
      renderApp('/sets/s1')

      await userEvent.click(await screen.findByRole('button', { name: 'Tải thêm' }, LOAD_TIMEOUT))

      await waitFor(async () => expect(await findRecordRows()).toHaveLength(2))
      const [firstRow, secondRow] = await findRecordRows()
      expect(firstRow).toHaveTextContent('Phone X')
      expect(secondRow).toHaveTextContent('Phone Y')
      expect(listKnowledgeRecords).toHaveBeenLastCalledWith({ path: { setId: 's1' }, query: { after: 'r1' } })
      expect(screen.queryByRole('button', { name: 'Tải thêm' })).not.toBeInTheDocument()
    })

    it('hides load more on the last page', async () => {
      vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([first])))
      renderApp('/sets/s1')

      await findRecordRows()

      expect(screen.queryByRole('button', { name: 'Tải thêm' })).not.toBeInTheDocument()
    })

    it('keeps rows when loading more fails', async () => {
      vi.mocked(listKnowledgeRecords)
        .mockResolvedValueOnce(ok(aRecordPage([first], 'r1')))
        .mockResolvedValueOnce(networkFailure())
      renderApp('/sets/s1')

      await userEvent.click(await screen.findByRole('button', { name: 'Tải thêm' }, LOAD_TIMEOUT))

      expect(await screen.findByText(GENERIC_ERROR_MESSAGE)).toBeInTheDocument()
      expect(await findRecordRows()).toHaveLength(1)
      expect(screen.getByRole('button', { name: 'Tải thêm' })).toBeEnabled()
    })

    it('drops a late page after a reload', async () => {
      let resolveMore: (value: unknown) => void = () => {}
      const stockField = aField({ key: 'stock', label: 'Tồn kho', required: false })
      vi.mocked(listKnowledgeFields)
        .mockResolvedValueOnce(ok([nameField, priceField]))
        .mockResolvedValueOnce(ok([nameField, priceField, stockField]))
      vi.mocked(createKnowledgeField).mockResolvedValue(ok(stockField))
      vi.mocked(listKnowledgeRecords).mockImplementation((options) => (options.query?.after
        ? new Promise((resolve) => { resolveMore = resolve })
        : Promise.resolve(ok(aRecordPage([first], 'r1')))) as never)
      renderApp('/sets/s1')
      await userEvent.click(await screen.findByRole('button', { name: 'Tải thêm' }, LOAD_TIMEOUT))

      await userEvent.click(screen.getByRole('button', { name: 'Thêm trường' }))
      await userEvent.type(screen.getByRole('textbox', { name: 'Key' }), 'stock')
      await userEvent.type(screen.getByRole('textbox', { name: 'Tên hiển thị' }), 'Tồn kho')
      await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))
      await screen.findByRole('columnheader', { name: 'Tồn kho' })
      await waitFor(() => expect(listKnowledgeRecords).toHaveBeenCalledTimes(3))
      await act(async () => resolveMore(ok(aRecordPage([second]))))

      expect(screen.queryByText('Phone Y')).not.toBeInTheDocument()
      expect(await findRecordRows()).toHaveLength(1)
    })
  })
})
