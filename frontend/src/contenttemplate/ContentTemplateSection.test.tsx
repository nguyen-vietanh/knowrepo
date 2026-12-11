import { ThemeProvider } from '@mui/material/styles'
import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import {
  getContentTemplate,
  getKnowledgeSet,
  listKnowledgeFields,
  listKnowledgeRecords,
  updateContentTemplate,
} from '../api/generated'
import KnowledgeSetDetailPage from '../knowledgeset/KnowledgeSetDetailPage'
import { aField, aRecordPage, aSet, fail, networkFailure, ok } from '../testing/apiResults'
import { renderApp } from '../testing/renderApp'
import theme from '../theme'

vi.mock('../api/generated')

const TEMPLATE = 'Sản phẩm {{name}}\ngiá {{price}}'

async function openEditor() {
  const edit = await screen.findByRole('button', { name: 'Sửa template nội dung' })
  await waitFor(() => expect(edit).toBeEnabled())
  await userEvent.click(edit)
}

describe('ContentTemplateSection', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([aField({ key: 'name' }), aField()]))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([])))
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: TEMPLATE }))
  })

  it('shows the template between fields and records', async () => {
    renderApp('/sets/s1')

    const template = await screen.findByText('Sản phẩm {{name}} giá {{price}}')
    expect(template.textContent).toBe(TEMPLATE)
    expect(template).toHaveStyle({ whiteSpace: 'pre-wrap' })
    expect(getContentTemplate).toHaveBeenCalledWith({ path: { setId: 's1' } })
    const fieldsHeading = screen.getByRole('heading', { level: 2, name: 'Trường dữ liệu' })
    const templateHeading = screen.getByRole('heading', { level: 2, name: 'Template nội dung' })
    const recordsHeading = screen.getByRole('heading', { level: 2, name: 'Bản ghi' })
    expect(fieldsHeading.compareDocumentPosition(templateHeading) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
    expect(templateHeading.compareDocumentPosition(recordsHeading) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Sửa template nội dung' })).toBeEnabled()
  })

  it('shows the empty state', async () => {
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))

    renderApp('/sets/s1')

    expect(await screen.findByText('Tập này chưa có template nội dung.')).toBeInTheDocument()
  })

  it('retries after a failure', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(getContentTemplate)
      .mockResolvedValueOnce(networkFailure())
      .mockResolvedValueOnce(ok({ contentTemplate: TEMPLATE }))
    renderApp('/sets/s1')

    const retry = await screen.findByRole('button', { name: 'Thử lại' })
    expect(screen.getByRole('button', { name: 'Sửa template nội dung' })).toBeDisabled()
    await userEvent.click(retry)

    expect(await screen.findByText('Sản phẩm {{name}} giá {{price}}')).toBeInTheDocument()
    expect(getContentTemplate).toHaveBeenCalledTimes(2)
  })

  it('shows the set not found state when the set is gone', async () => {
    vi.mocked(getContentTemplate).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))

    renderApp('/sets/s1')

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
  })

  it('saves the template', async () => {
    vi.mocked(updateContentTemplate).mockResolvedValue(ok({ contentTemplate: 'Mới {{name}}' }))
    renderApp('/sets/s1')

    await openEditor()
    const box = within(screen.getByRole('dialog')).getByRole('textbox', { name: 'Template' })
    expect(box).toHaveValue(TEMPLATE)
    await userEvent.clear(box)
    await userEvent.click(box)
    await userEvent.paste('Mới {{name}}')
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(screen.getByText('Mới {{name}}')).toBeInTheDocument()
    expect(await screen.findByText('Đã lưu template nội dung.')).toBeInTheDocument()
    expect(getContentTemplate).toHaveBeenCalledTimes(1)
  })

  it('shows the set not found state when saving to a gone set', async () => {
    vi.mocked(updateContentTemplate).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderApp('/sets/s1')

    await openEditor()
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
  })

  it('ignores the template of a previous set', async () => {
    let resolveFirst: (value: unknown) => void = () => {}
    vi.mocked(getKnowledgeSet).mockImplementation(
      (options) => Promise.resolve(ok(aSet({ id: options.path.id }))) as never,
    )
    vi.mocked(getContentTemplate).mockImplementation((options) => (options.path.setId === 's1'
      ? new Promise((resolve) => { resolveFirst = resolve })
      : Promise.resolve(ok({ contentTemplate: 'Mới' }))) as never)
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
    await screen.findByRole('heading', { level: 2, name: 'Template nội dung' })

    await userEvent.click(screen.getByRole('link', { name: 'khác' }))
    expect(await screen.findByText('Mới')).toBeInTheDocument()
    await act(async () => resolveFirst(ok({ contentTemplate: 'Cũ' })))

    expect(screen.queryByText('Cũ')).not.toBeInTheDocument()
  })
})
