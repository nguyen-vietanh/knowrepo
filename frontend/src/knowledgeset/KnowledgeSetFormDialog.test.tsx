import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createKnowledgeSet, updateKnowledgeSet, type KnowledgeSetResponse } from '../api/generated'
import { aSet, fail, ok } from '../testing/apiResults'
import theme from '../theme'
import KnowledgeSetFormDialog from './KnowledgeSetFormDialog'

vi.mock('../api/generated')

const onClose = vi.fn()
const onSaved = vi.fn()
const onNotFound = vi.fn()
const onTemplateNotFound = vi.fn()

function renderDialog(set?: KnowledgeSetResponse) {
  render(
    <ThemeProvider theme={theme}>
      <KnowledgeSetFormDialog
        templateId={set ? undefined : 't1'}
        set={set}
        onClose={onClose}
        onSaved={onSaved}
        onNotFound={onNotFound}
        onTemplateNotFound={onTemplateNotFound}
      />
    </ThemeProvider>,
  )
}

describe('KnowledgeSetFormDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('creates a set in the template with exactly what was typed', async () => {
    vi.mocked(createKnowledgeSet).mockResolvedValue(ok(aSet()))
    renderDialog()
    expect(screen.getByRole('heading', { name: 'Tạo tập tri thức' })).toBeInTheDocument()

    await userEvent.type(screen.getByRole('textbox', { name: 'Tên' }), '  Điện thoại  ')
    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(createKnowledgeSet).toHaveBeenCalledWith({
      path: { templateId: 't1' },
      body: { name: '  Điện thoại  ', description: '' },
    })
    expect(onSaved).toHaveBeenCalledWith(aSet())
  })

  it('prefills and updates an existing set', async () => {
    vi.mocked(updateKnowledgeSet).mockResolvedValue(ok(aSet()))
    renderDialog(aSet())
    expect(screen.getByRole('heading', { name: 'Sửa tập tri thức' })).toBeInTheDocument()
    expect(screen.getByRole('textbox', { name: 'Tên' })).toHaveValue('Điện thoại')

    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(updateKnowledgeSet).toHaveBeenCalledWith({
      path: { id: 's1' },
      body: { name: 'Điện thoại', description: 'Các dòng điện thoại' },
    })
  })

  it('shows validation errors under the fields', async () => {
    vi.mocked(createKnowledgeSet).mockResolvedValue(fail({
      code: 'VALIDATION_FAILED',
      errors: [
        { code: 'REQUIRED', fields: ['name'], params: {} },
        { code: 'TOO_LONG', fields: ['description'], params: { max: 1000 } },
      ],
    }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(screen.getByText('Không được để trống.')).toBeInTheDocument()
    expect(screen.getByText('Tối đa 1000 ký tự.')).toBeInTheDocument()
  })

  it('reports a missing set on edit', async () => {
    vi.mocked(updateKnowledgeSet).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderDialog(aSet())

    await userEvent.click(screen.getByRole('button', { name: 'Lưu' }))

    expect(onNotFound).toHaveBeenCalled()
  })

  it('reports a missing template on create', async () => {
    vi.mocked(createKnowledgeSet).mockResolvedValue(fail({ code: 'TEMPLATE_NOT_FOUND', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Tạo' }))

    expect(onTemplateNotFound).toHaveBeenCalled()
  })
})
