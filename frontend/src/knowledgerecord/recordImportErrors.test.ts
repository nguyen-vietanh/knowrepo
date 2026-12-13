import { describe, expect, it } from 'vitest'
import type { ErrorDetail } from '../api/generated'
import { aField } from '../testing/apiResults'
import { toImportErrorMessages } from './recordImportErrors'

const fields = [
  aField({ key: 'name', type: 'TEXT' }),
  aField({ key: 'price', type: 'NUMBER' }),
  aField({ key: 'releasedOn', type: 'DATE' }),
]
const detail = (code: string, paths: string[], params = {}) => ({ code, fields: paths, params }) as ErrorDetail

describe('toImportErrorMessages', () => {
  it('names the row and the column of a cell error', () =>
    expect(toImportErrorMessages([
      detail('INVALID_TYPE', ['price'], { row: 5, type: 'NUMBER' }),
      detail('REQUIRED', ['name'], { row: 7 }),
      detail('TOO_LONG', ['name'], { row: 8, max: 10000 }),
      detail('INVALID_FORMAT', ['releasedOn'], { row: 9 }),
    ], fields)).toEqual([
      'Dòng 5, cột price: Phải là số.',
      'Dòng 7, cột name: Không được để trống.',
      'Dòng 8, cột name: Tối đa 10000 ký tự.',
      'Dòng 9, cột releasedOn: Ngày không hợp lệ.',
    ]))

  it('explains header errors', () =>
    expect(toImportErrorMessages([
      detail('DUPLICATE_COLUMN', ['name']),
      detail('UNKNOWN_FIELD', ['gia']),
      detail('REQUIRED', ['price']),
    ], fields)).toEqual([
      'Cột “name” bị lặp lại.',
      'Cột “gia” không có trong tập.',
      'Thiếu cột bắt buộc “price”.',
    ]))

  it('explains an unreadable file', () =>
    expect(toImportErrorMessages([detail('INVALID_CSV', [])], fields)).toEqual(['File CSV không đọc được.']))

  it('explains a row with the wrong number of cells', () =>
    expect(toImportErrorMessages([detail('INVALID_CSV', [], { row: 4 })], fields))
      .toEqual(['Dòng 4: số ô không khớp với dòng tiêu đề.']))
})
