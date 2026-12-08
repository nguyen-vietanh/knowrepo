import type { KnowledgeFieldResponse } from '../api/generated'

export type RecordInputs = Record<string, string>

const numberFormat = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 20 })

function toRequestValue(field: KnowledgeFieldResponse, input: string): unknown {
  switch (field.type) {
    case 'NUMBER': {
      const parsed = Number(input)
      return input.trim() !== '' && Number.isFinite(parsed) ? parsed : input
    }
    case 'BOOLEAN':
      return input === 'true'
    default:
      return input
  }
}

export function toRequestValues(fields: KnowledgeFieldResponse[], inputs: RecordInputs): Record<string, unknown> {
  const values: Record<string, unknown> = {}
  for (const field of fields) {
    const input = inputs[field.key] ?? ''
    if (input !== '') {
      values[field.key] = toRequestValue(field, input)
    }
  }
  return values
}

export function toRecordInputs(fields: KnowledgeFieldResponse[], values: Record<string, unknown>): RecordInputs {
  return Object.fromEntries(
    fields.map((field) => [field.key, values[field.key] === undefined ? '' : String(values[field.key])]),
  )
}

export function formatRecordValue(field: KnowledgeFieldResponse, value: unknown): string {
  if (value === undefined) {
    return ''
  }
  switch (field.type) {
    case 'NUMBER':
      return numberFormat.format(value as number)
    case 'BOOLEAN':
      return value ? 'Có' : 'Không'
    case 'DATE': {
      const [year, month, day] = String(value).split('-')
      return `${day}/${month}/${year}`
    }
    default:
      return String(value)
  }
}
