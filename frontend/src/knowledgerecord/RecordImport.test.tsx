import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent, { type UserEvent } from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  getContentTemplate,
  getKnowledgeSet,
  getRecordImport,
  importKnowledgeRecords,
  listKnowledgeFields,
  listKnowledgeRecords,
} from '../api/generated'
import { GENERIC_ERROR_MESSAGE } from '../error/genericErrorMessage'
import { aField, anImport, aRecord, aRecordPage, aSet, fail, networkFailure, ok } from '../testing/apiResults'
import { renderApp } from '../testing/renderApp'

vi.mock('../api/generated')

// The set page loads the set, then its fields, then its records: slower than one request when the suite runs in parallel.
const LOAD_TIMEOUT = { timeout: 5_000 }
// Each test waits up to LOAD_TIMEOUT for the page and then uploads, so it needs more than the default 5 s.
const TEST_TIMEOUT = { timeout: 15_000 }

const csvFile = new File(['name,price\n'], 'sanpham.csv', { type: 'text/csv' })

async function uploadCsv(user: UserEvent = userEvent.setup()) {
  await user.upload(await screen.findByLabelText('Nhập CSV', {}, LOAD_TIMEOUT), csvFile)
}

function importButton() {
  return screen.getByRole('button', { name: 'Nhập CSV' })
}

describe('record import', TEST_TIMEOUT, () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getContentTemplate).mockResolvedValue(ok({ contentTemplate: null }))
    vi.mocked(getKnowledgeSet).mockResolvedValue(ok(aSet()))
    vi.mocked(listKnowledgeFields).mockResolvedValue(ok([aField({ key: 'name', type: 'TEXT' }), aField()]))
    vi.mocked(listKnowledgeRecords).mockResolvedValue(ok(aRecordPage([aRecord()])))
  })

  describe('upload', () => {
    it('uploads the file and shows the import in progress', async () => {
      vi.mocked(importKnowledgeRecords).mockResolvedValue(ok(anImport()))
      renderApp('/sets/s1')

      await uploadCsv()

      expect(await screen.findByText('Đang nhập “sanpham.csv”…')).toBeInTheDocument()
      expect(importKnowledgeRecords).toHaveBeenCalledWith({ path: { setId: 's1' }, body: { file: csvFile } })
      expect(importButton()).toHaveAttribute('aria-disabled', 'true')
    })

    it('uploads the same file again', async () => {
      vi.mocked(importKnowledgeRecords).mockResolvedValue(networkFailure())
      renderApp('/sets/s1')

      await uploadCsv()
      await waitFor(() => expect(importButton()).not.toHaveAttribute('aria-disabled', 'true'))
      await uploadCsv()

      await waitFor(() => expect(importKnowledgeRecords).toHaveBeenCalledTimes(2))
    })

    it('says the file is too large', async () => {
      vi.mocked(importKnowledgeRecords).mockResolvedValue({ data: undefined, error: {}, status: 413 } as never)
      renderApp('/sets/s1')

      await uploadCsv()

      expect(await screen.findByText('File quá lớn.')).toBeInTheDocument()
    })

    it('shows the generic error when the upload fails', async () => {
      vi.mocked(importKnowledgeRecords).mockResolvedValue(networkFailure())
      renderApp('/sets/s1')

      await uploadCsv()

      expect(await screen.findByText(GENERIC_ERROR_MESSAGE)).toBeInTheDocument()
      expect(importButton()).not.toHaveAttribute('aria-disabled', 'true')
    })

    it('shows not found when the set is gone on upload', async () => {
      vi.mocked(importKnowledgeRecords).mockResolvedValue(fail({ code: 'SET_NOT_FOUND', errors: [] }))
      renderApp('/sets/s1')

      await uploadCsv()

      expect(await screen.findByText('Không tìm thấy tập tri thức.')).toBeInTheDocument()
    })

    it('does not offer the import without fields', async () => {
      vi.mocked(listKnowledgeFields).mockResolvedValue(ok([]))
      renderApp('/sets/s1')

      await screen.findByText('Hãy thêm trường dữ liệu trước khi nhập bản ghi.', {}, LOAD_TIMEOUT)

      expect(importButton()).toHaveAttribute('aria-disabled', 'true')
    })
  })
  describe('progress', () => {
    async function advance(milliseconds: number) {
      await act(() => vi.advanceTimersByTimeAsync(milliseconds))
    }

    async function startImport() {
      const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
      await uploadCsv(user)
      await screen.findByText('Đang nhập “sanpham.csv”…')
    }

    beforeEach(() => {
      vi.useFakeTimers({ shouldAdvanceTime: true })
      vi.mocked(importKnowledgeRecords).mockResolvedValue(ok(anImport()))
    })

    afterEach(() => {
      vi.useRealTimers()
    })

    it('polls until the import is done and reloads the records', async () => {
      vi.mocked(getRecordImport)
        .mockResolvedValueOnce(ok(anImport({ status: 'PROCESSING' })))
        .mockResolvedValue(ok(anImport({ status: 'DONE', importedCount: 3 })))
      renderApp('/sets/s1')
      await startImport()

      await advance(2000)
      expect(screen.getByText('Đang nhập “sanpham.csv”…')).toBeInTheDocument()
      await advance(2000)

      expect(await screen.findByText('Đã nhập 3 bản ghi.')).toBeInTheDocument()
      expect(screen.queryByText('Đang nhập “sanpham.csv”…')).not.toBeInTheDocument()
      expect(getRecordImport).toHaveBeenCalledWith({ path: { id: 'i1' } })
      await waitFor(() => expect(listKnowledgeRecords).toHaveBeenCalledTimes(2))
      expect(importButton()).not.toHaveAttribute('aria-disabled', 'true')
    })

    it('lists the errors of a failed import', async () => {
      vi.mocked(getRecordImport).mockResolvedValue(ok(anImport({
        status: 'FAILED',
        errors: [{ code: 'INVALID_TYPE', fields: ['price'], params: { row: 5, type: 'NUMBER' } }],
      })))
      renderApp('/sets/s1')
      await startImport()

      await advance(2000)

      const alert = await screen.findByText('Không nhập được “sanpham.csv”. Chưa có bản ghi nào được thêm.')
      expect(screen.getByText('Dòng 5, cột price: Phải là số.')).toBeInTheDocument()
      expect(importButton()).not.toHaveAttribute('aria-disabled', 'true')
      await userEvent.click(within(alert.closest('[role="alert"]') as HTMLElement).getByRole('button', { name: 'Close' }))
      expect(screen.queryByText('Dòng 5, cột price: Phải là số.')).not.toBeInTheDocument()
    })

    it('explains a failed import without details', async () => {
      vi.mocked(getRecordImport).mockResolvedValue(ok(anImport({ status: 'FAILED', errors: [] })))
      renderApp('/sets/s1')
      await startImport()

      await advance(2000)

      await screen.findByText('Không nhập được “sanpham.csv”. Chưa có bản ghi nào được thêm.')
      expect(screen.getByText(GENERIC_ERROR_MESSAGE)).toBeInTheDocument()
    })

    it('stops following the import when a poll fails', async () => {
      vi.mocked(getRecordImport).mockResolvedValue(networkFailure())
      renderApp('/sets/s1')
      await startImport()

      await advance(2000)

      expect(await screen.findByText(GENERIC_ERROR_MESSAGE)).toBeInTheDocument()
      expect(screen.queryByText('Đang nhập “sanpham.csv”…')).not.toBeInTheDocument()
      expect(importButton()).not.toHaveAttribute('aria-disabled', 'true')
    })

    it('gives up on an import that stays unfinished', async () => {
      vi.mocked(getRecordImport).mockImplementation(async () => ok(anImport({ status: 'PROCESSING' })))
      renderApp('/sets/s1')
      await startImport()

      for (let poll = 0; poll < 16; poll++) {
        await advance(2000)
      }

      expect(await screen.findByText('Việc nhập “sanpham.csv” vẫn chưa xong. Hãy tải lại trang sau ít phút để xem kết quả.'))
        .toBeInTheDocument()
      expect(screen.queryByText('Đang nhập “sanpham.csv”…')).not.toBeInTheDocument()
      expect(importButton()).not.toHaveAttribute('aria-disabled', 'true')
      await advance(4000)
      expect(getRecordImport).toHaveBeenCalledTimes(16)
    })

    it('stops polling when the page is left', async () => {
      vi.mocked(getRecordImport).mockResolvedValue(ok(anImport({ status: 'PROCESSING' })))
      const { unmount } = renderApp('/sets/s1')
      await startImport()

      unmount()
      await advance(4000)

      expect(getRecordImport).not.toHaveBeenCalled()
    })
  })
})
