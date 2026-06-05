export interface VocabItem {
  word: string
  translation: string
  context: string
}

export interface Article {
  id: number
  title: string
  summary: string
  summaryZh: string | null
  keyVocabulary: VocabItem[]
  url: string
  sourceType: 'ARXIV' | 'GITHUB' | 'HUGGINGFACE' | 'BLOG'
  sourceName: string
  resourceType: 'CODE' | 'PAPER' | 'BLOG' | 'TUTORIAL'
  techFields: string[]
  mentionedModels: string | null
  stars: number | null
  hotScore: number
  authors: string | null
  publishedAt: string
  externalId: string | null
}

export interface PagedResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  hasNext: boolean
}

export interface SearchRequest {
  keyword: string
  resourceType: string | null
  techFields: string[]
  sortBy: 'latest' | 'hot'
  page: number
  size: number
}

export const RESOURCE_TYPES: Record<string, string> = {
  CODE: '开源代码',
  PAPER: '学术论文',
  BLOG: '官方公告',
  TUTORIAL: '技术教程',
}

export const TECH_FIELDS: Record<string, string> = {
  LLM: '大语言模型',
  MULTIMODAL: '多模态',
  DIFFUSION_VIDEO: '文生图/视频',
  AI_AGENT: 'AI Agent',
  AI_INFRA: '算力与推理优化',
}

export const SOURCE_ICONS: Record<string, string> = {
  ARXIV: '📄',
  GITHUB: '⭐',
  HUGGINGFACE: '🤗',
  BLOG: '📝',
}
