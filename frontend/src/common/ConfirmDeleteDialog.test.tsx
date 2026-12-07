import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { ApiError } from '../api/generated'
import { fail } from '../testing/apiResults'
import theme from '../theme'
import ConfirmDeleteDialog from './ConfirmDeleteDialog'

const onDeleted = vi.fn()

function renderDialog(errorMessages: Partial<Record<ApiError['code'], string>>) {
  render(
    <ThemeProvider theme={theme}>
      <ConfirmDeleteDialog
        title="Xoá?"
        warning="Không thể hoàn tác."
        notFoundCode="FIELD_NOT_FOUND"
        remove={() => Promise.resolve(fail({ code: 'SET_HAS_RECORDS', errors: [] }))}
        errorMessages={errorMessages}
        onClose={vi.fn()}
        onDeleted={onDeleted}
      />
    </ThemeProvider>,
  )
}

describe('ConfirmDeleteDialog', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('shows the message mapped to the error code', async () => {
    renderDialog({ SET_HAS_RECORDS: 'Không xoá được.' })

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Không xoá được.')
    expect(onDeleted).not.toHaveBeenCalled()
  })

  it('shows the generic error for an unmapped code', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    renderDialog({ SET_NOT_FOUND: 'x' })

    await userEvent.click(screen.getByRole('button', { name: 'Xoá' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Đã xảy ra lỗi. Vui lòng thử lại.')
  })
})
