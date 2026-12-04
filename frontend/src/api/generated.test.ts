import type { InternalAxiosRequestConfig } from 'axios'
import { afterEach, describe, expect, it } from 'vitest'
import { client } from './generated/client.gen'
import { getKnowledgeTemplate, searchKnowledgeTemplates } from './generated'

const originalAdapter = client.instance.defaults.adapter

function captureRequests(body: unknown) {
  const requests: InternalAxiosRequestConfig[] = []
  client.instance.defaults.adapter = async (config) => {
    requests.push(config)
    return { data: body, status: 200, statusText: 'OK', headers: {}, config }
  }
  return requests
}

describe('generated API client', () => {
  afterEach(() => {
    client.instance.defaults.adapter = originalAdapter
  })

  it('calls the backend relative to the page so the dev proxy and nginx serve it', async () => {
    const requests = captureRequests({ content: [] })

    await searchKnowledgeTemplates({ query: { q: 'sản phẩm' } })

    expect(requests[0].method).toBe('get')
    expect(client.instance.getUri(requests[0])).toBe('/api/knowledge-templates?q=s%E1%BA%A3n%20ph%E1%BA%A9m')
  })

  it('fills the id into the path', async () => {
    const requests = captureRequests({ id: '507f1f77bcf86cd799439011' })

    const { data } = await getKnowledgeTemplate({ path: { id: '507f1f77bcf86cd799439011' } })

    expect(requests[0].url).toBe('/api/knowledge-templates/507f1f77bcf86cd799439011')
    expect(data?.id).toBe('507f1f77bcf86cd799439011')
  })
})
