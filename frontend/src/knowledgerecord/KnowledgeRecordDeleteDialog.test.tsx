import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { deleteKnowledgeRecord, getContentTemplate, getKnowledgeSet, listKnowledgeFields, listKnowledgeRecords } from '../api/generated'
import { aField, aRecord, aRecordPage, aSet, fail, ok } from '../testing/apiResults'
import { renderApp } from '../testing/renderApp'

vi.mock('../api/generated')

// The set page loads the set, then its fields, then its records: slower than one request when the suite runs in parallel.
const LOAD_TIMEOUT = { timeout: 5_000 }

async function confirmDelete() {
  renderApp('/sets/s1')
  await userEvent.click(await screen.findByRole('button', { name: 'Xoá bản ghi' }, LOAD_TIMEOUT))
  const dialog = within(screen.getByRole('dialog'))
  await userEvent.click(dialog.getByRole('button', { name: 'Xoá' }))
}

describe('KnowledgeRecordDeleteDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([aField()]))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([aRecord()])))
  })

  it('asks before deleting', async () => {
    renderApp('/sets/s1')

    await userEvent.click(await screen.findByRole('button', { name: 'Xoá bản ghi' }, LOAD_TIMEOUT))

    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getByRole('heading', { name: 'Xoá bản ghi?' })).toBeInTheDocument()
    expect(dialog).toHaveTextContent('Dữ liệu và embedding của bản ghi sẽ bị xoá. Không thể hoàn tác.')
  })

  it('deletes the record', async () => {
    vi.mocked(deleteKnowledgeRecord).mockResolvedValue(ok(undefined))

    await confirmDelete()

    expect(deleteKnowledgeRecord).toHaveBeenCalledWith({ path: { id: 'r1' } })
    expect(await screen.findByText('Đã xoá bản ghi.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeRecords).toHaveBeenCalledTimes(2))
  })

  it('treats a missing record as deleted', async () => {
    vi.mocked(deleteKnowledgeRecord).mockResolvedValue(fail({ code: 'RECORD_NOT_FOUND', errors: [] }))

    await confirmDelete()

    expect(await screen.findByText('Đã xoá bản ghi.')).toBeInTheDocument()
  })
})
