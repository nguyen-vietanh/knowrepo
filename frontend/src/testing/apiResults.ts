import type {
  ApiError,
  KnowledgeFieldResponse,
  KnowledgeRecordResponse,
  KnowledgeSetResponse,
  KnowledgeTemplateResponse,
  PageMetadata,
  RecordImportResponse,
} from '../api/generated'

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

export function aSet(overrides?: Partial<KnowledgeSetResponse>): KnowledgeSetResponse {
  return {
    id: 's1',
    templateId: 't1',
    name: 'Điện thoại',
    description: 'Các dòng điện thoại',
    createdAt: '2026-12-07T02:00:00Z',
    updatedAt: '2026-12-07T03:30:00Z',
    ...overrides,
  }
}

export function aField(overrides?: Partial<KnowledgeFieldResponse>): KnowledgeFieldResponse {
  return { key: 'price', label: 'Giá (VNĐ)', type: 'NUMBER', required: true, ...overrides }
}

export function aPage<T>(content: T[], page?: Partial<PageMetadata>) {
  return {
    content,
    page: { size: 20, number: 0, totalElements: content.length, totalPages: content.length ? 1 : 0, ...page },
  }
}

export function aRecord(overrides?: Partial<KnowledgeRecordResponse>): KnowledgeRecordResponse {
  return {
    id: 'r1',
    setId: 's1',
    values: { price: 12000000 },
    embedding: { status: 'PENDING', error: null },
    createdAt: '2026-12-07T02:00:00Z',
    updatedAt: '2026-12-07T03:30:00Z',
    ...overrides,
  }
}

export function aRecordPage(items: KnowledgeRecordResponse[], nextCursor: string | null = null) {
  return { items, nextCursor }
}

export function anImport(overrides?: Partial<RecordImportResponse>): RecordImportResponse {
  return {
    id: 'i1',
    setId: 's1',
    fileName: 'sanpham.csv',
    status: 'PENDING',
    importedCount: 0,
    errors: [],
    createdAt: '2026-12-13T02:00:00Z',
    updatedAt: '2026-12-13T02:00:00Z',
    ...overrides,
  }
}
