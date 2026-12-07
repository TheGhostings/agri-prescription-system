import request from './request'
import type { KnowledgeHit } from './consult'

export interface SearchResponse {
  hits: KnowledgeHit[]
  degraded: boolean
  degradeReason?: string
}

export const knowledgeApi = {
  search(q: string, crop?: string) {
    return request.get<SearchResponse>('/knowledge/search', { params: { q, crop } })
  }
}
