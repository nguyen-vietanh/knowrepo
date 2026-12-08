import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { deleteKnowledgeField } from '../api/generated'
import { aField, fail, ok } from '../testing/apiResults'
import theme from '../theme'
import KnowledgeFieldDeleteDialog from './KnowledgeFieldDeleteDialog'

vi.mock('../api/generated')

const onDeleted = vi.fn()

function renderDialog() {
  render(
    <ThemeProvider theme={theme}>
      <KnowledgeFieldDeleteDialog setId="s1" field={aField()} onClose={vi.fn()} onDeleted={onDeleted} />
    </ThemeProvider>,
  )
}

describe('KnowledgeFieldDeleteDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('asks before deleting a field', () => {
    renderDialog()

    expect(screen.getByRole('heading', { name: 'Xoá trường “price”?' })).toBeInTheDocument()
    expect(screen.getByText('Không thể hoàn tác.')).toBeInTheDocument()
  })

  it('deletes the field', async () => {
    vi.mocked(deleteKnowledgeField).mockResolvedValue(ok(undefined))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(deleteKnowledgeField).toHaveBeenCalledWith({ path: { setId: 's1', key: 'price' } })
    expect(onDeleted).toHaveBeenCalled()
  })

  it('treats a missing field as deleted', async () => {
    vi.mocked(deleteKnowledgeField).mockResolvedValue(fail({ code: 'FIELD_NOT_FOUND', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(onDeleted).toHaveBeenCalled()
  })

  it('explains a field cannot be deleted from a set with records', async () => {
    vi.mocked(deleteKnowledgeField).mockResolvedValue(fail({ code: 'SET_HAS_RECORDS', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Tập đã có bản ghi nên không xoá được trường.')
  })

  it('explains the content template uses the field', async () => {
    vi.mocked(deleteKnowledgeField).mockResolvedValue(fail({ code: 'FIELD_IN_TEMPLATE', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert'))
      .toHaveTextContent('Template nội dung đang dùng trường này. Hãy bỏ {{price}} khỏi template trước.')
  })

  it('explains the set is gone', async () => {
    vi.mocked(deleteKnowledgeField).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Tập tri thức không còn tồn tại.')
  })
})
