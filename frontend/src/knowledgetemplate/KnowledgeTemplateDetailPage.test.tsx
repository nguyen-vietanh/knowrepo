import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  deleteKnowledgeTemplate,
  getKnowledgeTemplate,
  searchKnowledgeSets,
  searchKnowledgeTemplates,
  updateKnowledgeTemplate,
} from '../api/generated'
import { aPage, aTemplate, fail, ok } from '../testing/apiResults'
import { currentLocation, renderApp } from '../testing/renderApp'

vi.mock('../api/generated')

describe('KnowledgeTemplateDetailPage', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getKnowledgeTemplate).mockResolvedValue(ok(aTemplate()))
    vi.mocked(searchKnowledgeTemplates).mockResolvedValue(ok(aPage([])))
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([])))
  })

  it('shows the template', async () => {
    renderApp('/templates/t1')

    expect(await screen.findByRole('heading', { level: 1, name: 'Sản phẩm' })).toBeInTheDocument()
    expect(screen.getByText('Tri thức về sản phẩm')).toBeInTheDocument()
    expect(screen.getByRole('heading', { level: 2, name: 'Tập tri thức' })).toBeInTheDocument()
    expect(getKnowledgeTemplate).toHaveBeenCalledWith({ path: { id: 't1' } })
  })

  it('shows the not found state', async () => {
    vi.mocked(getKnowledgeTemplate).mockResolvedValue(fail({ code: 'TEMPLATE_NOT_FOUND', errors: [] }))

    renderApp('/templates/t1')

    expect(await screen.findByText('Không tìm thấy mẫu tri thức.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Về danh sách mẫu' })).toHaveAttribute('href', '/templates')
  })

  it('shows the saved values after editing', async () => {
    vi.mocked(updateKnowledgeTemplate).mockResolvedValue(ok(aTemplate({ name: 'Dịch vụ' })))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('button', { name: 'Sửa' }))
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByRole('heading', { level: 1, name: 'Dịch vụ' })).toBeInTheDocument()
  })

  it('returns to the list after deleting', async () => {
    vi.mocked(deleteKnowledgeTemplate).mockResolvedValue(ok({}))
    renderApp('/templates/t1')

    await userEvent.click(await screen.findByRole('button', { name: 'Xoá' }))
    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    await waitFor(() => expect(currentLocation()).toBe('/templates'))
  })
})
