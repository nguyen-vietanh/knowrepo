import type { ApiError, KnowledgeTemplateResponse, PageMetadata } from '../api/generated'

export function ok(data: unknown): never {
  return { data, error: undefined } as never
}

export function fail(error: ApiError): never {
  return { data: undefined, error } as never
}

export function networkFailure(): never {
  return { data: undefined, error: {} } as never
}

export function aTemplate(overrides?: Partial<KnowledgeTemplateResponse>): KnowledgeTemplateResponse {
  return {
    id: 't1',
    name: 'Sản phẩm',
    description: 'Tri thức về sản phẩm',
    createdAt: '2026-12-04T03:00:00Z',
    updatedAt: '2026-12-07T03:30:00Z',
    ...overrides,
  }
}

export function aPage(content: KnowledgeTemplateResponse[], page?: Partial<PageMetadata>) {
  return {
    content,
    page: { size: 20, number: 0, totalElements: content.length, totalPages: content.length ? 1 : 0, ...page },
  }
}
