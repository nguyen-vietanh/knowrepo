import type { KnowledgeFieldResponse } from '../api/generated'

export const FIELD_TYPE_LABELS: Record<KnowledgeFieldResponse['type'], string> = {
  TEXT: 'Văn bản',
  NUMBER: 'Số',
  BOOLEAN: 'Đúng/sai',
  DATE: 'Ngày',
}
