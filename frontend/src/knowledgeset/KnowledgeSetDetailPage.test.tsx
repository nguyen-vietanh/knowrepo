import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  deleteKnowledgeSet,
  getContentTemplate,
  getKnowledgeSet,
  getKnowledgeTemplate,
  listKnowledgeFields,
  listKnowledgeRecords,
  searchKnowledgeSets,
  updateKnowledgeSet,
} from '../api/generated'
import { aPage, aRecordPage, aSet, aTemplate, fail, networkFailure, ok } from '../testing/apiResults'
import { currentLocation, renderApp } from '../testing/renderApp'

vi.mock('../api/generated')

describe('KnowledgeSetDetailPage', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([])))
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(getKnowledgeTemplate).mockResolvedValue(ok(aTemplate()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([]))
    vi.mocked(searchKnowledgeSets).mockResolvedValue(ok(aPage([])))
  })

  it('shows the set', async () => {
    renderApp('/sets/s1')

    expect(await screen.findByRole('heading', { level: 1, name: 'Điện thoại' })).toBeInTheDocument()
    expect(screen.getByText('Các dòng điện thoại')).toBeInTheDocument()
    expect(screen.getByRole('heading', { level: 2, name: 'Bản ghi' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Mẫu tri thức' })).toHaveAttribute('href', '/templates/t1')
    expect(getKnowledgeSet).toHaveBeenCalledWith({ path: { id: 's1' } })
  })

  it('shows the not found state', async () => {
    vi.mocked(getKnowledgeSet).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))

    renderApp('/sets/s1')

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Về danh sách mẫu' })).toHaveAttribute('href', '/templates')
  })

  it('shows the retry alert on failure', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(getKnowledgeSet).mockResolvedValueOnce(networkFailure())
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Thử lại' }))

    expect(await screen.findByRole('heading', { level: 1, name: 'Điện thoại' })).toBeInTheDocument()
  })

  it('shows the saved values after editing', async () => {
    vi.mocked(updateKnowledgeSet).mockResolvedValue(ok(aSet({ name: 'Máy tính bảng' })))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Sửa' }))
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByRole('heading', { level: 1, name: 'Máy tính bảng' })).toBeInTheDocument()
    expect(screen.getByText('Đã lưu thay đổi.')).toBeInTheDocument()
  })

  it('shows the not found state when the set was deleted while editing', async () => {
    vi.mocked(updateKnowledgeSet).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Sửa' }))
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
  })

  it('returns to the template after deleting', async () => {
    vi.mocked(deleteKnowledgeSet).mockResolvedValue(ok({}))
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Xoá' }))
    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    await waitFor(() => expect(currentLocation()).toBe('/templates/t1'))
  })
})
