import type { ErrorDetail } from '../api/generated'

export type FieldErrors = { fields: Record<string, string>; form: string[] }

export const NO_FIELD_ERRORS: FieldErrors = { fields: {}, form: [] }

function messageOf(detail: ErrorDetail): string {
  switch (detail.code) {
    case 'REQUIRED':
      return 'Không được để trống.'
    case 'TOO_LONG':
      return `Tối đa ${detail.params.max} ký tự.`
    case 'INVALID_FORMAT':
      return 'Chỉ gồm chữ cái không dấu, chữ số và dấu _, không bắt đầu bằng chữ số.'
    case 'UNKNOWN_PLACEHOLDER':
      return `Không có trường với key “${detail.params.placeholder}”.`
    default:
      return 'Giá trị không hợp lệ.'
  }
}

function belongsToForm(detail: ErrorDetail, formFields: readonly string[]): boolean {
  return detail.fields.length > 0 && detail.fields.every((field) => formFields.includes(field))
}

export function toFieldErrors(details: ErrorDetail[], formFields: readonly string[]): FieldErrors {
  const fields: Record<string, string> = {}
  const form: string[] = []
  for (const detail of details) {
    const message = messageOf(detail)
    if (!belongsToForm(detail, formFields)) {
      form.push(message)
    }
    for (const field of detail.fields.filter((name) => formFields.includes(name))) {
      fields[field] = fields[field] ? `${fields[field]} ${message}` : message
    }
  }
  return { fields, form }
}
