import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createKnowledgeField, updateKnowledgeField, type KnowledgeFieldResponse } from '../api/generated'
import { aField, fail, networkFailure, ok } from '../testing/apiResults'
import theme from '../theme'
import KnowledgeFieldFormDialog from './KnowledgeFieldFormDialog'

vi.mock('../api/generated')

// Opening the MUI select is slow when the whole suite runs in parallel.
const SLOW_TEST_TIMEOUT_MS = 15_000

const onSaved = vi.fn()
const onFieldNotFound = vi.fn()
const onSetNotFound = vi.fn()

function renderDialog(field?: KnowledgeFieldResponse) {
  render(
    <ThemeProvider theme={theme}>
      <KnowledgeFieldFormDialog
        setId="s1"
        field={field}
        onClose={vi.fn()}
        onSaved={onSaved}
        onFieldNotFound={onFieldNotFound}
        onSetNotFound={onSetNotFound}
      />
    </ThemeProvider>,
  )
}

async function fillKeyAndLabel(key: string, label: string) {
  await userEvent.type(screen.getByRole('textbox', { name: 'Key' }), key)
  await userEvent.type(screen.getByRole('textbox', { name: 'Tên hiển thị' }), label)
}

async function submitNewField() {
  renderDialog()
  await fillKeyAndLabel('price', 'Giá')
  await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))
}

async function submitEditedField() {
  renderDialog(aField())
  await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))
}

describe('KnowledgeFieldFormDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('adds a field with what the user typed', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(ok(aField()))
    renderDialog()

    await fillKeyAndLabel(' price ', 'Giá')
    await userEvent.click(screen.getByRole('combobox', { name: 'Kiểu' }))
    await userEvent.click(screen.getByRole('option', { name: 'Số' }))
    await userEvent.click(screen.getByRole('checkbox', { name: 'Bắt buộc' }))
    await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))

    expect(createKnowledgeField).toHaveBeenCalledWith({
      path: { setId: 's1' },
      body: { key: ' price ', label: 'Giá', type: 'NUMBER', required: true },
    })
    expect(onSaved).toHaveBeenCalledWith(aField())
  }, SLOW_TEST_TIMEOUT_MS)

  it('defaults to a text field that is not required', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(ok(aField()))
    renderDialog()
    expect(screen.getByRole('heading', { name: 'Thêm trường dữ liệu' })).toBeInTheDocument()
    expect(screen.getByRole('textbox', { name: 'Key' })).toHaveAccessibleDescription('Không đổi được sau khi tạo.')

    await fillKeyAndLabel('name', 'Tên')
    await userEvent.click(screen.getByRole('button', { name: 'Thêm' }))

    expect(createKnowledgeField).toHaveBeenCalledWith({
      path: { setId: 's1' },
      body: { key: 'name', label: 'Tên', type: 'TEXT', required: false },
    })
  })

  it('shows validation errors under their fields', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(fail({
      code: 'VALIDATION_FAILED',
      errors: [
        { code: 'INVALID_FORMAT', fields: ['key'], params: {} },
        { code: 'TOO_LONG', fields: ['label'], params: { max: 100 } },
      ],
    }))

    await submitNewField()

    expect(screen.getByRole('textbox', { name: 'Key' })).toHaveAccessibleDescription(
      'Chỉ gồm chữ cái không dấu, chữ số và dấu _, không bắt đầu bằng chữ số.',
    )
    expect(screen.getByRole('textbox', { name: 'Tên hiển thị' })).toHaveAccessibleDescription('Tối đa 100 ký tự.')
  })

  it('shows a taken key under the key field', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(fail({ code: 'FIELD_KEY_TAKEN', errors: [] }))

    await submitNewField()

    expect(screen.getByRole('textbox', { name: 'Key' })).toHaveAccessibleDescription('Key này đã có trong tập.')
  })

  it('explains a required field cannot be added', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(fail({ code: 'SET_HAS_RECORDS', errors: [] }))

    await submitNewField()

    expect(screen.getByRole('alert')).toHaveTextContent('Tập đã có bản ghi nên không thêm được trường bắt buộc.')
  })

  it('edits a field without changing its key', async () => {
    vi.mocked(updateKnowledgeField).mockResolvedValue(ok(aField()))
    renderDialog(aField())
    expect(screen.getByRole('heading', { name: 'Sửa trường dữ liệu' })).toBeInTheDocument()
    const key = screen.getByRole('textbox', { name: 'Key' })
    expect(key).toBeDisabled()
    expect(key).toHaveValue('price')
    expect(key).not.toHaveAccessibleDescription()

    const label = screen.getByRole('textbox', { name: 'Tên hiển thị' })
    await userEvent.clear(label)
    await userEvent.type(label, 'Giá bán')
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(updateKnowledgeField).toHaveBeenCalledWith({
      path: { setId: 's1', key: 'price' },
      body: { label: 'Giá bán', type: 'NUMBER', required: true },
    })
  })

  it('explains only the label can change', async () => {
    vi.mocked(updateKnowledgeField).mockResolvedValue(fail({ code: 'SET_HAS_RECORDS', errors: [] }))

    await submitEditedField()

    expect(screen.getByRole('alert')).toHaveTextContent('Tập đã có bản ghi nên chỉ đổi được tên hiển thị.')
  })

  it('reports a missing field', async () => {
    vi.mocked(updateKnowledgeField).mockResolvedValue(fail({ code: 'FIELD_NOT_FOUND', errors: [] }))

    await submitEditedField()

    expect(onFieldNotFound).toHaveBeenCalled()
  })

  it('reports a missing set', async () => {
    vi.mocked(createKnowledgeField).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))

    await submitNewField()

    expect(onSetNotFound).toHaveBeenCalled()
  })

  it('shows the generic error on failure', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(createKnowledgeField).mockResolvedValue(networkFailure())

    await submitNewField()

    expect(screen.getByRole('alert')).toHaveTextContent('Đã xảy ra lỗi. Vui lòng thử lại.')
  })
})
