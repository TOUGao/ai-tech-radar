import { findByExternalId, insert } from './db.js'

async function crawlArxiv() {
  const cats = ['cs.CL', 'cs.CV', 'cs.AI', 'cs.LG']
  let newCount = 0

  for (const cat of cats) {
    try {
      const url = `http://export.arxiv.org/api/query?search_query=cat:${cat}&sortBy=submittedDate&sortOrder=descending&maxResults=25`
      const resp = await fetch(url, { headers: { 'User-Agent': 'AI-Tech-Radar/1.0' } })
      const xml = await resp.text()
      const entries = xml.split('<entry>').slice(1)

      for (const entry of entries) {
        const id = match(entry, /<id>([^<]+)<\/id>/)
        const arxivId = id?.includes('/abs/') ? id.split('/abs/')[1] : id
        if (!arxivId || findByExternalId('arxiv:' + arxivId)) continue

        const title = cleanHtml(match(entry, /<title[^>]*>([^<]+)<\/title>/))
        const summary = cleanHtml(match(entry, /<summary[^>]*>([^<]+)<\/summary>/))
        const published = match(entry, /<published>([^<]+)<\/published>/) || new Date().toISOString()
        const authors = [...entry.matchAll(/<name>([^<]+)<\/name>/g)].map(m => m[1])
        const techFields = inferTechFields(title, summary)
        const models = extractModels(title, summary)

        insert({
          external_id: 'arxiv:' + arxivId,
          title: title || 'Untitled',
          summary: truncate(summary, 2000),
          url: 'https://arxiv.org/abs/' + arxivId,
          source_type: 'ARXIV',
          source_name: `arXiv (${cat})`,
          resource_type: 'PAPER',
          tech_fields: techFields,
          mentioned_models: models || null,
          stars: 0,
          hot_score: computeHotScore(0, 0, published),
          authors: authors.slice(0, 10).join(', ') || null,
          published_at: published,
          search_text: `${title} ${summary} ${models || ''} ${techFields.join(' ')}`.toLowerCase()
        })
        newCount++
      }
    } catch (e) {
      console.error(`arXiv crawl error (${cat}):`, e.message)
    }
  }
  console.log(`arXiv: ${newCount} new papers (total: ${newCount})`)
}

async function crawlGithub() {
  let newCount = 0
  try {
    const query = 'topic:machine-learning+OR+topic:deep-learning+OR+topic:llm+OR+topic:generative-ai+language:python&sort=stars&order=desc&per_page=20'
    const url = `https://api.github.com/search/repositories?q=${query}`
    const resp = await fetch(url, {
      headers: { 'Accept': 'application/vnd.github.v3+json', 'User-Agent': 'AI-Tech-Radar/1.0' }
    })
    const data = await resp.json()

    for (const item of data.items || []) {
      const fullName = item.full_name
      if (findByExternalId('github:' + fullName)) continue

      const desc = item.description || ''
      const lang = item.language || ''
      const stars = item.stargazers_count || 0
      const pushedAt = item.pushed_at || new Date().toISOString()
      const techFields = inferTechFields(fullName + ' ' + desc, desc)

      insert({
        external_id: 'github:' + fullName,
        title: `${fullName}${lang ? ' [' + lang + ']' : ''}`,
        summary: desc,
        url: item.html_url || '',
        source_type: 'GITHUB',
        source_name: 'GitHub',
        resource_type: 'CODE',
        tech_fields: techFields,
        mentioned_models: null,
        stars,
        hot_score: computeHotScore(stars, stars, pushedAt),
        authors: item.owner?.login || null,
        published_at: pushedAt,
        search_text: `${fullName} ${desc} ${lang} ${techFields.join(' ')}`.toLowerCase()
      })
      newCount++
    }
  } catch (e) {
    console.error('GitHub crawl error:', e.message)
  }
  console.log(`GitHub: ${newCount} new repos`)
}

async function crawlHuggingFace() {
  let newCount = 0
  try {
    const url = 'https://huggingface.co/api/models?sort=downloads&direction=-1&limit=20&filter=text-generation,image-text-to-text,text-to-image,text-to-video'
    const resp = await fetch(url, { headers: { 'User-Agent': 'AI-Tech-Radar/1.0' } })
    const items = await resp.json()

    for (const item of items || []) {
      const modelId = item.id || item.modelId
      if (!modelId || findByExternalId('hf:' + modelId)) continue

      const pipelineTag = item.pipeline_tag || ''
      const tags = (item.tags || []).slice(0, 10)
      const desc = `${pipelineTag} | Tags: ${tags.join(', ')}`
      const downloads = item.downloads || 0
      const techFields = inferTechFields(modelId, desc)

      insert({
        external_id: 'hf:' + modelId,
        title: modelId,
        summary: desc,
        url: 'https://huggingface.co/' + modelId,
        source_type: 'HUGGINGFACE',
        source_name: 'Hugging Face',
        resource_type: 'CODE',
        tech_fields: techFields,
        mentioned_models: null,
        stars: Math.floor(downloads / 100),
        hot_score: computeHotScore(Math.floor(downloads / 100), 0, new Date().toISOString()),
        authors: item.author || null,
        published_at: new Date().toISOString(),
        search_text: `${modelId} ${desc} ${techFields.join(' ')}`.toLowerCase()
      })
      newCount++
    }
  } catch (e) {
    console.error('HuggingFace crawl error:', e.message)
  }
  console.log(`HuggingFace: ${newCount} new models`)
}

// ── Helpers ──────────────────────────────────────────

function match(str, regex) {
  const m = str.match(regex)
  return m ? m[1] : null
}

function cleanHtml(str) {
  if (!str) return ''
  return str.replace(/<[^>]+>/g, ' ').replace(/&amp;/g, '&').replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/\s+/g, ' ').trim()
}

function truncate(s, n) {
  if (!s) return ''
  return s.length <= n ? s : s.slice(0, n - 3) + '...'
}

function inferTechFields(title, summary) {
  const text = ((title || '') + ' ' + (summary || '')).toLowerCase()
  const fields = []

  if (/llm|large language model|transformer\b|gpt|claude|gemini|llama|language model/i.test(text))
    fields.push('LLM')
  if (/multimodal|vision-language|image.text|visual question|text-to-image/i.test(text))
    fields.push('MULTIMODAL')
  if (/diffusion|gan\b|generative adversarial|text-to-video|image generat|stable diffusion|dall/i.test(text))
    fields.push('DIFFUSION_VIDEO')
  if (/agent\b|tool.use|function.call|autonomous|multi-agent/i.test(text))
    fields.push('AI_AGENT')
  if (/inference optim|quantiz|fine-tun|gpu|tpu|distributed training|mixture of expert/i.test(text))
    fields.push('AI_INFRA')

  if (fields.length === 0) fields.push('LLM')
  return fields
}

function extractModels(title, summary) {
  const text = ((title || '') + ' ' + (summary || '')).toLowerCase()
  const known = ['GPT-4o', 'GPT-4', 'GPT-3.5', 'Claude-3.5', 'Claude-3', 'Llama-3', 'Llama-4',
    'Gemini', 'Gemma', 'Grok', 'Mistral', 'Mixtral', 'Qwen', 'DeepSeek',
    'Stable Diffusion', 'DALL-E', 'Midjourney', 'Sora', 'Phi-3']
  const found = known.filter(m => text.includes(m.toLowerCase()))
  return found.length > 0 ? found.join(',') : null
}

function computeHotScore(stars, prevStars, publishedAt) {
  let score = 0
  if (stars > 0) score += Math.log10(stars + 1) * 2
  if (prevStars > 0 && stars > 0) {
    score += ((stars - prevStars) / prevStars) * 10
  }
  const hoursAgo = (Date.now() - new Date(publishedAt).getTime()) / 3600000
  score += Math.max(0, 48 - hoursAgo) * 0.5
  return score
}

export { crawlArxiv, crawlGithub, crawlHuggingFace }
