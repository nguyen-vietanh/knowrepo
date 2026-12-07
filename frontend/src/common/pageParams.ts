export function parsePage(value: string | null): number {
  const page = Number(value)
  return value !== null && Number.isInteger(page) && page >= 0 ? page : 0
}

export function withPage(params: URLSearchParams, page: number): URLSearchParams {
  if (page === 0) {
    params.delete('page')
  } else {
    params.set('page', String(page))
  }
  return params
}
