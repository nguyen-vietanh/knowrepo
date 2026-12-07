import { ThemeProvider } from '@mui/material/styles'
import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createKnowledgeTemplate, updateKnowledgeTemplate, type KnowledgeTemplateResponse } from '../api/generated'
import { aTemplate, fail, networkFailure, ok } from '../testing/apiResults'
import theme from '../theme'
import KnowledgeTemplateFormDialog from './KnowledgeTemplateFormDialog'

vi.mock('../api/generated')

const onClose = vi.fn()
const onSaved = vi.fn()
const onNotFound = vi.fn()

function renderDialog(template?: KnowledgeTemplateResponse) {
  render(
    <ThemeProvider theme={theme}>
      <KnowledgeTemplateFormDialog template={template} onClose={onClose} onSaved={onSaved} onNotFound={onNotFound} />
    </ThemeProvider>,
  )
}

describe('KnowledgeTemplateFormDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('creates a template with exactly what was typed', async () => {
    vi.mocked(createKnowledgeTemplate).mockResolvedValue(ok(aTemplate()))
    renderDialog()

    await userEvent.type(screen.getByRole('textbox', { name: 'Tên' }), '  Sản phẩm  ')
    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(createKnowledgeTemplate).toHaveBeenCalledWith({ body: { name: '  Sản phẩm  ', description: '' } })
    expect(onSaved).toHaveBeenCalledWith(aTemplate())
  })

  it('prefills and updates an existing template', async () => {
    vi.mocked(updateKnowledgeTemplate).mockResolvedValue(ok(aTemplate({ name: 'Dịch vụ' })))
    renderDialog(aTemplate())
    const nameField = screen.getByRole('textbox', { name: 'Tên' })
    expect(nameField).toHaveValue('Sản phẩm')

    await userEvent.clear(nameField)
    await userEvent.type(nameField, 'Dịch vụ')
    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(updateKnowledgeTemplate).toHaveBeenCalledWith({
      path: { id: 't1' },
      body: { name: 'Dịch vụ', description: 'Tri thức về sản phẩm' },
    })
  })

  it('shows server field errors under the matching fields', async () => {
    vi.mocked(createKnowledgeTemplate).mockResolvedValue(fail({
      code: 'VALIDATION_FAILED',
      errors: [
        { code: 'REQUIRED', fields: ['name'], params: {} },
        { code: 'TOO_LONG', fields: ['description'], params: { max: 1000 } },
      ],
    }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(screen.getByRole('textbox', { name: 'Tên' })).toHaveAccessibleDescription('Không được để trống.')
    expect(screen.getByRole('textbox', { name: 'Mô tả' })).toHaveAccessibleDescription('Tối đa 1000 ký tự.')
    expect(onSaved).not.toHaveBeenCalled()
  })

  it('shows a whole-form error at the top of the form', async () => {
    vi.mocked(createKnowledgeTemplate).mockResolvedValue(fail({
      code: 'VALIDATION_FAILED',
      errors: [{ code: 'REQUIRED', fields: [], params: {} }],
    }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Không được để trống.')
  })

  it('reports a template deleted elsewhere', async () => {
    vi.mocked(updateKnowledgeTemplate).mockResolvedValue(fail({ code: 'TEMPLATE_NOT_FOUND', errors: [] }))
    renderDialog(aTemplate())

    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(onNotFound).toHaveBeenCalled()
  })

  it('shows the generic error when the network fails', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(createKnowledgeTemplate).mockResolvedValue(networkFailure())
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Đã xảy ra lỗi. Vui lòng thử lại.')
    expect(onSaved).not.toHaveBeenCalled()
    expect(screen.getByRole('dialog')).toBeInTheDocument()
  })

  it('sends one request when the submit button is clicked twice', async () => {
    vi.mocked(createKnowledgeTemplate).mockReturnValue(new Promise(() => {}) as never)
    renderDialog()

    await userEvent.dblClick(screen.getByRole('button', { name: 'Tạo' }))

    expect(createKnowledgeTemplate).toHaveBeenCalledTimes(1)
  })

  it('stays open when Escape is pressed while saving', async () => {
    vi.mocked(createKnowledgeTemplate).mockReturnValue(new Promise(() => {}) as never)
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(onClose).not.toHaveBeenCalled()
  })
})
