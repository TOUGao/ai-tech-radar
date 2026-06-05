import { search, findById, rowToResponse } from './db.js'
import { translateText } from './translate.js'

const RESOURCE_TYPE = ['CODE', 'PAPER', 'BLOG', 'TUTORIAL']
const TECH_FIELD = ['LLM', 'MULTIMODAL', 'DIFFUSION_VIDEO', 'AI_AGENT', 'AI_INFRA']

export function initRoutes(app) {

  app.post('/api/v1/search', (req, res) => {
    try { res.json(search(req.body)) } catch (e) { res.status(500).json({ error: e.message }) }
  })

  app.get('/api/v1/articles', (req, res) => {
    const { page = 0, size = 20, sortBy = 'latest' } = req.query
    res.json(search({ page: +page, size: +size, sortBy }))
  })

  app.get('/api/v1/articles/:id', (req, res) => {
    const a = findById(+req.params.id)
    if (!a) return res.status(404).json({ error: 'Not found' })
    res.json(rowToResponse(a))
  })

  app.get('/api/v1/meta/resource-types', (_, res) => res.json(RESOURCE_TYPE))
  app.get('/api/v1/meta/tech-fields', (_, res) => res.json(TECH_FIELD))
  app.get('/api/v1/health', (_, res) => res.send('OK'))

  app.post('/api/v1/translate', async (req, res) => {
    try {
      const { text, from = 'auto', to = 'zh' } = req.body
      const translated = await translateText(text, from, to)
      res.json({ original: text, translated })
    } catch (e) {
      res.json({ original: text, translated: text })
    }
  })
}
