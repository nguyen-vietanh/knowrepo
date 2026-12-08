import { describe, expect, it } from 'vitest'
import type { ErrorDetail } from '../api/generated'
import { aField } from '../testing/apiResults'
import { toRecordFieldErrors } from './recordFieldErrors'

const fields = [
  aField({ key: 'name', type: 'TEXT' }),
  aField({ key: 'price', type: 'NUMBER' }),
  aField({ key: 'releasedOn', type: 'DATE' }),
  aField({ key: 'inStock', type: 'BOOLEAN' }),
]
const detail = (code: string, path: string, params = {}) => ({ code, fields: [path], params }) as ErrorDetail

describe('toRecordFieldErrors', () => {
  it('puts messages under their field', () =>
    expect(toRecordFieldErrors([
      detail('REQUIRED', 'values.name'),
      detail('TOO_LONG', 'values.name', { max: 10000 }),
      detail('INVALID_TYPE', 'values.price', { type: 'NUMBER' }),
      detail('INVALID_FORMAT', 'values.releasedOn'),
      detail('INVALID_TYPE', 'values.inStock', { type: 'BOOLEAN' }),
    ], fields)).toEqual({
      fields: {
        name: 'Không được để trống. Tối đa 10000 ký tự.',
        price: 'Phải là số.',
        releasedOn: 'Ngày không hợp lệ.',
        inStock: 'Giá trị không đúng kiểu.',
      },
      form: [],
    }))

  it('explains a number too large', () =>
    expect(toRecordFieldErrors([detail('INVALID_FORMAT', 'values.price')], fields).fields.price).toBe('Số quá lớn.'))

  it('puts unknown fields at the top of the form', () =>
    expect(toRecordFieldErrors([detail('UNKNOWN_FIELD', 'values.old')], fields)).toEqual({
      fields: {},
      form: ['Trường dữ liệu đã thay đổi, hãy đóng hộp thoại và thử lại.'],
    }))

  it('puts errors outside the fields at the top of the form', () =>
    expect(toRecordFieldErrors([detail('REQUIRED', 'values')], fields).form).toEqual(['Không được để trống.']))
})
