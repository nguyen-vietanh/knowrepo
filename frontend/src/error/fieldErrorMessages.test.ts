import { describe, expect, it } from 'vitest'
import { toFieldErrors } from './fieldErrorMessages'

const formFields = ['name', 'description'] as const

describe('toFieldErrors', () => {
  it('maps REQUIRED to its message under the field', () => {
    expect(toFieldErrors([{ code: 'REQUIRED', fields: ['name'], params: {} }], formFields))
      .toEqual({ fields: { name: 'Không được để trống.' }, form: [] })
  })

  it('fills max into the TOO_LONG message', () => {
    const errors = toFieldErrors([{ code: 'TOO_LONG', fields: ['description'], params: { max: 1000 } }], formFields)

    expect(errors.fields.description).toBe('Tối đa 1000 ký tự.')
  })

  it('maps INVALID_FORMAT to its message', () => {
    const errors = toFieldErrors([{ code: 'INVALID_FORMAT', fields: ['name'], params: {} }], formFields)

    expect(errors.fields.name).toBe('Chỉ gồm chữ cái không dấu, chữ số và dấu _, không bắt đầu bằng chữ số.')
  })

  it('uses a fallback message for an unknown code', () => {
    const errors = toFieldErrors([{ code: 'NEW_CODE' as never, fields: ['name'], params: {} }], formFields)

    expect(errors.fields.name).toBe('Giá trị không hợp lệ.')
  })

  it('puts an error without fields on the form', () => {
    expect(toFieldErrors([{ code: 'REQUIRED', fields: [], params: {} }], formFields))
      .toEqual({ fields: {}, form: ['Không được để trống.'] })
  })

  it('puts an error for a field the form does not have on the form', () => {
    const errors = toFieldErrors([{ code: 'REQUIRED', fields: ['owner'], params: {} }], formFields)

    expect(errors.form).toEqual(['Không được để trống.'])
  })

  it('marks every field of a multi-field error', () => {
    const errors = toFieldErrors([{ code: 'REQUIRED', fields: ['name', 'description'], params: {} }], formFields)

    expect(Object.keys(errors.fields)).toEqual(['name', 'description'])
  })

  it('joins two errors on the same field', () => {
    const errors = toFieldErrors([
      { code: 'REQUIRED', fields: ['name'], params: {} },
      { code: 'TOO_LONG', fields: ['name'], params: { max: 100 } },
    ], formFields)

    expect(errors.fields.name).toBe('Không được để trống. Tối đa 100 ký tự.')
  })

  it('names the unknown placeholder', () => {
    const errors = toFieldErrors(
      [{ code: 'UNKNOWN_PLACEHOLDER', fields: ['contentTemplate'], params: { placeholder: 'colour' } }],
      ['contentTemplate'],
    )

    expect(errors.fields.contentTemplate).toBe('Không có trường với key “colour”.')
  })

  it('keeps the spaces of an unknown placeholder', () => {
    const errors = toFieldErrors(
      [{ code: 'UNKNOWN_PLACEHOLDER', fields: ['contentTemplate'], params: { placeholder: ' name ' } }],
      ['contentTemplate'],
    )

    expect(errors.fields.contentTemplate).toBe('Không có trường với key “ name ”.')
  })
})
