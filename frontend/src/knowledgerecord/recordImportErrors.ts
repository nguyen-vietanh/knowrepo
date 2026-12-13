import type { ErrorDetail, KnowledgeFieldResponse } from '../api/generated'
import { valueErrorMessage } from './recordFieldErrors'

function invalidCsvMessage(row: unknown): string {
  return row === undefined ? 'File CSV không đọc được.' : `Dòng ${row}: số ô không khớp với dòng tiêu đề.`
}

function cellMessage(detail: ErrorDetail, row: unknown, fields: KnowledgeFieldResponse[]): string {
  const [column] = detail.fields
  const field = fields.find((candidate) => candidate.key === column)
  return `Dòng ${row}, cột ${column}: ${valueErrorMessage(detail, field)}`
}

function headerMessage(detail: ErrorDetail): string {
  const [column] = detail.fields
  switch (detail.code) {
    case 'DUPLICATE_COLUMN':
      return `Cột “${column}” bị lặp lại.`
    case 'UNKNOWN_FIELD':
      return `Cột “${column}” không có trong tập.`
    case 'REQUIRED':
      return `Thiếu cột bắt buộc “${column}”.`
    default:
      return valueErrorMessage(detail, undefined)
  }
}

function messageOf(detail: ErrorDetail, fields: KnowledgeFieldResponse[]): string {
  const row = detail.params.row
  if (detail.code === 'INVALID_CSV') {
    return invalidCsvMessage(row)
  }
  return row === undefined ? headerMessage(detail) : cellMessage(detail, row, fields)
}

export function toImportErrorMessages(details: ErrorDetail[], fields: KnowledgeFieldResponse[]): string[] {
  return details.map((detail) => messageOf(detail, fields))
}
