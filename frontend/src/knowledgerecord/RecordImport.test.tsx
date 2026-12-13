import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  getContentTemplate,
  getKnowledgeSet,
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

const csvFile = new File(['name,price\n'], 'sanpham.csv', { type: 'text/csv' })

async function uploadCsv() {
  await userEvent.upload(await screen.findByLabelText('Nhập CSV', {}, LOAD_TIMEOUT), csvFile)
}

function importButton() {
  return screen.getByRole('button', { name: 'Nhập CSV' })
}

describe('record import', () => {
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
})
