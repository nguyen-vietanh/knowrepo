import type { RecordEmbeddingResponse } from '../api/generated'

export const EMBEDDING_STATUS_LABELS: Record<RecordEmbeddingResponse['status'], string> = {
  PENDING: 'Đang chờ',
  PROCESSING: 'Đang xử lý',
  DONE: 'Xong',
  FAILED: 'Lỗi',
}
