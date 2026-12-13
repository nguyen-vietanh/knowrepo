import type { ErrorDetail, KnowledgeFieldResponse } from '../api/generated'
import type { FieldErrors } from '../error/fieldErrorMessages'

const VALUE_PATH_PREFIX = 'values.'

function invalidFormatMessage(field: KnowledgeFieldResponse | undefined): string {
  switch (field?.type) {
    case 'DATE':
      return 'Ngày không hợp lệ.'
    case 'NUMBER':
      return 'Số quá lớn.'
    default:
      return 'Giá trị không hợp lệ.'
  }
}

export function valueErrorMessage(detail: ErrorDetail, field: KnowledgeFieldResponse | undefined): string {
  switch (detail.code) {
    case 'REQUIRED':
      return 'Không được để trống.'
    case 'TOO_LONG':
      return `Tối đa ${detail.params.max} ký tự.`
    case 'INVALID_TYPE':
      return detail.params.type === 'NUMBER' ? 'Phải là số.' : 'Giá trị không đúng kiểu.'
    case 'INVALID_FORMAT':
      return invalidFormatMessage(field)
    case 'UNKNOWN_FIELD':
      return 'Trường dữ liệu đã thay đổi, hãy đóng hộp thoại và thử lại.'
    default:
      return 'Giá trị không hợp lệ.'
  }
}

function fieldOf(detail: ErrorDetail, fields: KnowledgeFieldResponse[]): KnowledgeFieldResponse | undefined {
  const [path, ...rest] = detail.fields
  if (rest.length > 0 || !path?.startsWith(VALUE_PATH_PREFIX)) {
    return undefined
  }
  return fields.find((field) => field.key === path.slice(VALUE_PATH_PREFIX.length))
}

export function toRecordFieldErrors(details: ErrorDetail[], fields: KnowledgeFieldResponse[]): FieldErrors {
  const errors: FieldErrors = { fields: {}, form: [] }
  for (const detail of details) {
    const field = fieldOf(detail, fields)
    const message = valueErrorMessage(detail, field)
    if (field === undefined) {
      errors.form.push(message)
    } else {
      const current = errors.fields[field.key]
      errors.fields[field.key] = current ? `${current} ${message}` : message
    }
  }
  return errors
}
