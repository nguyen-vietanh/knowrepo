import { ThemeProvider } from '@mui/material/styles'
import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { deleteKnowledgeTemplate } from '../api/generated'
import { aTemplate, fail, ok } from '../testing/apiResults'
import theme from '../theme'
import KnowledgeTemplateDeleteDialog from './KnowledgeTemplateDeleteDialog'

vi.mock('../api/generated')

const onClose = vi.fn()
const onDeleted = vi.fn()

function renderDialog() {
  render(
    <ThemeProvider theme={theme}>
      <KnowledgeTemplateDeleteDialog template={aTemplate()} onClose={onClose} onDeleted={onDeleted} />
    </ThemeProvider>,
  )
}

describe('KnowledgeTemplateDeleteDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('shows the template name and the cascade warning', () => {
    renderDialog()

    expect(screen.getByRole('heading', { name: 'Xoá mẫu “Sản phẩm”?' })).toBeInTheDocument()
    expect(screen.getByText('Mọi tập tri thức và bản ghi trong mẫu này cũng sẽ bị xoá. Không thể hoàn tác.'))
      .toBeInTheDocument()
  })

  it('deletes the template', async () => {
    vi.mocked(deleteKnowledgeTemplate).mockResolvedValue(ok({}))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(deleteKnowledgeTemplate).toHaveBeenCalledWith({ path: { id: 't1' } })
    expect(onDeleted).toHaveBeenCalled()
  })

  it('treats a template that is already gone as deleted', async () => {
    vi.mocked(deleteKnowledgeTemplate).mockResolvedValue(fail({ code: 'TEMPLATE_NOT_FOUND', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(onDeleted).toHaveBeenCalled()
  })

  it('keeps the dialog open with the generic error on failure', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(deleteKnowledgeTemplate).mockResolvedValue(fail({ code: 'INTERNAL_ERROR', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Đã xảy ra lỗi. Vui lòng thử lại.')
    expect(onDeleted).not.toHaveBeenCalled()
  })

  it('sends one request when delete is clicked twice', async () => {
    vi.mocked(deleteKnowledgeTemplate).mockReturnValue(new Promise(() => {}) as never)
    renderDialog()

    await userEvent.dblClick(screen.getByRole('button', { name: 'Xoá' }))

    expect(deleteKnowledgeTemplate).toHaveBeenCalledTimes(1)
  })

  it('stays open when Escape is pressed while deleting', async () => {
    vi.mocked(deleteKnowledgeTemplate).mockReturnValue(new Promise(() => {}) as never)
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(onClose).not.toHaveBeenCalled()
  })
})
