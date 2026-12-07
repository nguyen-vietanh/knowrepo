import { describe, expect, it } from 'vitest'
import { formatDateTime } from './formatDateTime'

describe('formatDateTime', () => {
  it('formats a timestamp as Vietnamese date and time', () => {
    expect(formatDateTime('2026-12-07T12:00:00Z')).toMatch(/^\d{2}:\d{2} 07\/12\/2026$/)
  })
})
