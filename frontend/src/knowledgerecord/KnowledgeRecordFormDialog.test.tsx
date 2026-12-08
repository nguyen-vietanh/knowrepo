import { fireEvent, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  createKnowledgeRecord,
  getContentTemplate,
  getKnowledgeSet,
  listKnowledgeFields,
  listKnowledgeRecords,
  updateKnowledgeRecord,
} from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { aField, aRecord, aRecordPage, aSet, fail, networkFailure, ok } from '../testing/apiResults'
import { renderApp } from '../testing/renderApp'

vi.mock('../api/generated')

// The set page loads the set, then its fields, then its records: slower than one request when the suite runs in parallel.
const LOAD_TIMEOUT = { timeout: 5_000 }

// Opening the MUI select is slow when the whole suite runs in parallel.
const SLOW_TEST_TIMEOUT_MS = 15_000

const fields = [
  aField({ key: 'name', label: 'Tên', type: 'TEXT', required: true }),
  aField({ key: 'price', label: 'Giá', type: 'NUMBER', required: false }),
  aField({ key: 'inStock', label: 'Còn hàng', type: 'BOOLEAN', required: false }),
  aField({ key: 'releasedOn', label: 'Ngày ra mắt', type: 'DATE', required: false }),
]
const record = aRecord({ values: { name: 'A', price: 1.5, inStock: false, releasedOn: '2026-02-01' } })

async function openAddDialog() {
  renderApp('/sets/s1')
  await userEvent.click(await screen.findByRole('button', { name: 'Thêm bản ghi' }, LOAD_TIMEOUT))
  return within(screen.getByRole('dialog'))
}

async function openEditDialog() {
  renderApp('/sets/s1')
  await userEvent.click(await screen.findByRole('button', { name: 'Sửa bản ghi' }, LOAD_TIMEOUT))
  return within(screen.getByRole('dialog'))
}

describe('KnowledgeRecordFormDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok(fields))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([record])))
  })

  it('creates a record from typed values', async () => {
    vi.mocked(createKnowledgeRecord).mockResolvedValue(ok(record))
    const dialog = await openAddDialog()

    await userEvent.type(dialog.getByRole('textbox', { name: 'Tên' }), 'Phone X')
    await userEvent.type(dialog.getByRole('textbox', { name: 'Giá' }), '12')
    await userEvent.click(dialog.getByRole('combobox', { name: 'Còn hàng' }))
    await userEvent.click(screen.getByRole('option', { name: 'Có' }))
    fireEvent.change(dialog.getByLabelText('Ngày ra mắt'), { target: { value: '2026-02-01' } })
    await userEvent.click(dialog.getByRole('button', { name: 'Thêm' }))

    expect(createKnowledgeRecord).toHaveBeenCalledWith({
      path: { setId: 's1' },
      body: { values: { name: 'Phone X', price: 12, inStock: true, releasedOn: '2026-02-01' } },
    })
    expect(await screen.findByText('Đã thêm bản ghi.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeRecords).toHaveBeenCalledTimes(2))
  }, SLOW_TEST_TIMEOUT_MS)

  it('marks required fields and does not block submit', async () => {
    vi.mocked(createKnowledgeRecord).mockResolvedValue(ok(record))
    const dialog = await openAddDialog()

    expect(dialog.getByText('Tên').closest('label')).toHaveTextContent('*')
    await userEvent.click(dialog.getByRole('button', { name: 'Thêm' }))

    expect(createKnowledgeRecord).toHaveBeenCalledWith({ path: { setId: 's1' }, body: { values: {} } })
  })

  it('shows server errors under their field', async () => {
    vi.mocked(createKnowledgeRecord).mockResolvedValue(fail({
      code: 'VALIDATION_FAILED',
      errors: [
        { code: 'REQUIRED', fields: ['values.name'], params: {} },
        { code: 'INVALID_TYPE', fields: ['values.price'], params: { type: 'NUMBER' } },
        { code: 'UNKNOWN_FIELD', fields: ['values.old'], params: {} },
      ],
    }))
    const dialog = await openAddDialog()

    await userEvent.click(dialog.getByRole('button', { name: 'Thêm' }))

    expect(await dialog.findByText('Không được để trống.')).toBeInTheDocument()
    expect(dialog.getByRole('textbox', { name: 'Giá' })).toHaveAccessibleDescription('Phải là số.')
    expect(dialog.getByRole('alert')).toHaveTextContent('Trường dữ liệu đã thay đổi, hãy đóng hộp thoại và thử lại.')
  })

  it('shows the generic error for other failures', async () => {
    vi.mocked(createKnowledgeRecord).mockResolvedValue(networkFailure())
    const dialog = await openAddDialog()

    await userEvent.click(dialog.getByRole('button', { name: 'Thêm' }))

    expect(await dialog.findByRole('alert')).toHaveTextContent(GENERIC_ERROR_MESSAGE)
  })

  it('edits a record with prefilled values', async () => {
    vi.mocked(updateKnowledgeRecord).mockResolvedValue(ok(record))
    const dialog = await openEditDialog()

    expect(dialog.getByRole('textbox', { name: 'Tên' })).toHaveValue('A')
    expect(dialog.getByRole('textbox', { name: 'Giá' })).toHaveValue('1.5')
    expect(dialog.getByRole('combobox', { name: 'Còn hàng' })).toHaveTextContent('Không')
    expect(dialog.getByLabelText('Ngày ra mắt')).toHaveValue('2026-02-01')
    await userEvent.click(dialog.getByRole('button', { name: 'Lưu' }))

    expect(updateKnowledgeRecord).toHaveBeenCalledWith({
      path: { id: 'r1' },
      body: { values: { name: 'A', price: 1.5, inStock: false, releasedOn: '2026-02-01' } },
    })
    expect(await screen.findByText('Đã lưu thay đổi.')).toBeInTheDocument()
  })

  it('reports a record deleted elsewhere', async () => {
    vi.mocked(updateKnowledgeRecord).mockResolvedValue(fail({ code: 'RECORD_NOT_FOUND', errors: [] }))
    const dialog = await openEditDialog()

    await userEvent.click(dialog.getByRole('button', { name: 'Lưu' }))

    expect(await screen.findByText('Bản ghi không còn tồn tại.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    await waitFor(() => expect(listKnowledgeRecords).toHaveBeenCalledTimes(2))
  })

  it('shows not found when the set is gone', async () => {
    vi.mocked(createKnowledgeRecord).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    const dialog = await openAddDialog()

    await userEvent.click(dialog.getByRole('button', { name: 'Thêm' }))

    expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
  })
})
