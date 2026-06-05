import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const DATA_PATH = path.join(__dirname, '..', 'data', 'articles.json')

function load() {
  try {
    if (fs.existsSync(DATA_PATH)) {
      return JSON.parse(fs.readFileSync(DATA_PATH, 'utf-8'))
    }
  } catch (e) {
    console.error('Failed to load data:', e.message)
  }
  return []
}

function save(articles) {
  const dir = path.dirname(DATA_PATH)
  if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true })
  fs.writeFileSync(DATA_PATH, JSON.stringify(articles, null, 2), 'utf-8')
}

// ── In-memory store ──────────────────────────────────
let articles = load()

function getDb() { return articles }

function findByExternalId(externalId) {
  return articles.find(a => a.external_id === externalId) || null
}

function insert(article) {
  article.id = articles.length > 0 ? Math.max(...articles.map(a => a.id)) + 1 : 1
  article.crawled_at = new Date().toISOString()
  article.updated_at = article.crawled_at
  articles.push(article)
  save(articles)
  return article
}

function findById(id) {
  return articles.find(a => a.id === id) || null
}

function update(id, fields) {
  const idx = articles.findIndex(a => a.id === id)
  if (idx === -1) return null
  articles[idx] = { ...articles[idx], ...fields, updated_at: new Date().toISOString() }
  save(articles)
  return articles[idx]
}

/** 查找所有未经过 AI 处理的文章 (没有 summary_zh) */
function findUnprocessed(limit = 10) {
  return articles.filter(a => !a.summary_zh && a.summary).slice(0, limit)
}

function search({ keyword, resourceType, techFields, sortBy = 'latest', page = 0, size = 20 }) {
  let filtered = [...articles]

  // Keyword filter (case-insensitive on search_text + summary_zh)
  if (keyword && keyword.trim()) {
    const kw = keyword.trim().toLowerCase()
    filtered = filtered.filter(a => 
      (a.search_text || '').includes(kw) ||
      (a.summary_zh || '').toLowerCase().includes(kw) ||
      (a.title || '').toLowerCase().includes(kw)
    )
  }

  // Resource type filter
  if (resourceType) {
    filtered = filtered.filter(a => a.resource_type === resourceType)
  }

  // Tech fields filter (OR within categories, AND across)
  if (techFields && techFields.length > 0) {
    filtered = filtered.filter(a => {
      const articleFields = Array.isArray(a.tech_fields) ? a.tech_fields : 
        (typeof a.tech_fields === 'string' ? JSON.parse(a.tech_fields) : [])
      return techFields.some(tf => articleFields.includes(tf))
    })
  }

  // Sort
  const sortCol = sortBy === 'hot' ? 'hot_score' : 'published_at'
  filtered.sort((a, b) => {
    const av = a[sortCol] || 0
    const bv = b[sortCol] || 0
    if (sortCol === 'published_at') {
      return new Date(bv).getTime() - new Date(av).getTime()
    }
    return bv - av
  })

  const total = filtered.length
  const safeSize = Math.min(Math.max(size, 1), 100)
  const offset = Math.max(page, 0) * safeSize
  const paged = filtered.slice(offset, offset + safeSize)

  return {
    content: paged.map(rowToResponse),
    page: Math.max(page, 0),
    size: safeSize,
    totalElements: total,
    totalPages: Math.ceil(total / safeSize),
    hasNext: offset + safeSize < total
  }
}

function rowToResponse(row) {
  return {
    id: row.id,
    title: row.title,
    summary: row.summary,
    summaryZh: row.summary_zh || null,
    keyVocabulary: row.key_vocabulary || [],
    url: row.url,
    sourceType: row.source_type,
    sourceName: row.source_name,
    resourceType: row.resource_type,
    techFields: Array.isArray(row.tech_fields) ? row.tech_fields :
      (typeof row.tech_fields === 'string' ? safeJson(row.tech_fields) : []),
    mentionedModels: row.mentioned_models || null,
    stars: row.stars || 0,
    hotScore: row.hot_score || 0,
    authors: row.authors || null,
    publishedAt: row.published_at,
    externalId: row.external_id || null
  }
}

function safeJson(str) {
  try { return JSON.parse(str) } catch { return [] }
}

export { getDb, findByExternalId, insert, findById, update, findUnprocessed, search, rowToResponse }
