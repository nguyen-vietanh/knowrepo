import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { deleteKnowledgeSet } from '../api/generated'
import { aSet, fail, networkFailure, ok } from '../testing/apiResults'
import theme from '../theme'
import KnowledgeSetDeleteDialog from './KnowledgeSetDeleteDialog'

vi.mock('../api/generated')

const onClose = vi.fn()
const onDeleted = vi.fn()

function renderDialog() {
  render(
    <ThemeProvider theme={theme}>
      <KnowledgeSetDeleteDialog set={aSet()} onClose={onClose} onDeleted={onDeleted} />
    </ThemeProvider>,
  )
}

describe('KnowledgeSetDeleteDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('asks before deleting a set', () => {
    renderDialog()

    expect(screen.getByRole('heading', { name: 'Xoá tập “Điện thoại”?' })).toBeInTheDocument()
    expect(screen.getByText('Mọi bản ghi trong tập này cũng sẽ bị xoá. Không thể hoàn tác.')).toBeInTheDocument()
  })

  it('deletes the set', async () => {
    vi.mocked(deleteKnowledgeSet).mockResolvedValue(ok({}))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(deleteKnowledgeSet).toHaveBeenCalledWith({ path: { id: 's1' } })
    expect(onDeleted).toHaveBeenCalled()
  })

  it('treats a missing set as deleted', async () => {
    vi.mocked(deleteKnowledgeSet).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(onDeleted).toHaveBeenCalled()
  })

  it('shows the generic error on failure', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    vi.mocked(deleteKnowledgeSet).mockResolvedValue(networkFailure())
    renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Đã xảy ra lỗi. Vui lòng thử lại.')
    expect(onDeleted).not.toHaveBeenCalled()
  })
})
