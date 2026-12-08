import { describe, expect, it } from 'vitest'
import { aField } from '../testing/apiResults'
import { formatRecordValue, toRecordInputs, toRequestValues } from './recordValues'

const text = aField({ key: 'name', type: 'TEXT', required: false })
const number = aField({ key: 'price', type: 'NUMBER' })
const flag = aField({ key: 'inStock', type: 'BOOLEAN' })
const date = aField({ key: 'releasedOn', type: 'DATE' })
const fields = [text, number, flag, date]

describe('toRequestValues', () => {
  it('omits empty inputs', () =>
    expect(toRequestValues(fields, { name: '', price: '', inStock: '', releasedOn: '' })).toEqual({}))

  it('keeps text as typed', () => expect(toRequestValues([text], { name: '  A  ' })).toEqual({ name: '  A  ' }))

  it('sends numbers as numbers', () => {
    expect(toRequestValues([number], { price: '12' })).toEqual({ price: 12 })
    expect(toRequestValues([number], { price: '1.5' })).toEqual({ price: 1.5 })
  })

  it('sends unparsable numbers as typed', () => {
    expect(toRequestValues([number], { price: '1,5' })).toEqual({ price: '1,5' })
    expect(toRequestValues([number], { price: 'abc' })).toEqual({ price: 'abc' })
    expect(toRequestValues([number], { price: '   ' })).toEqual({ price: '   ' })
    expect(toRequestValues([number], { price: '1e400' })).toEqual({ price: '1e400' })
  })

  it('sends booleans', () => {
    expect(toRequestValues([flag], { inStock: 'true' })).toEqual({ inStock: true })
    expect(toRequestValues([flag], { inStock: 'false' })).toEqual({ inStock: false })
  })

  it('sends dates as typed', () =>
    expect(toRequestValues([date], { releasedOn: '2026-02-01' })).toEqual({ releasedOn: '2026-02-01' }))
})

describe('toRecordInputs', () => {
  it('fills inputs from values', () =>
    expect(toRecordInputs(fields, { name: 'A', price: 1.5, inStock: false, releasedOn: '2026-02-01' }))
      .toEqual({ name: 'A', price: '1.5', inStock: 'false', releasedOn: '2026-02-01' }))

  it('fills empty inputs for absent values', () =>
    expect(toRecordInputs(fields, {})).toEqual({ name: '', price: '', inStock: '', releasedOn: '' }))
})

describe('formatRecordValue', () => {
  it('formats values for the table', () => {
    expect(formatRecordValue(text, 'A')).toBe('A')
    expect(formatRecordValue(number, 12000000)).toBe('12.000.000')
    expect(formatRecordValue(number, 1.23456)).toBe('1,23456')
    expect(formatRecordValue(flag, true)).toBe('Có')
    expect(formatRecordValue(flag, false)).toBe('Không')
    expect(formatRecordValue(date, '2026-02-01')).toBe('01/02/2026')
    expect(formatRecordValue(text, undefined)).toBe('')
  })
})
