import { findUnprocessed, update } from './db.js'

// ── 配置 ─────────────────────────────────────────────
const CONFIG = {
  // 默认使用 DeepSeek API（兼容 OpenAI 格式）
  apiKey: process.env.LLM_API_KEY || '',
  baseUrl: process.env.LLM_BASE_URL || 'https://api.deepseek.com/v1',
  model: process.env.LLM_MODEL || 'deepseek-chat',
  // 每天最多处理的文章数
  maxPerBatch: process.env.MAX_AI_BATCH ? +process.env.MAX_AI_BATCH : 5,
}

const SYSTEM_PROMPT = `你是一个专业的 AI 技术翻译与总结助手。请阅读以下英文技术内容，并返回**纯 JSON**（不要 markdown 代码块，不要额外解释），格式如下：

{
  "summary_zh": "用一段中文（100字以内）总结核心技术突破或主要内容。",
  "key_vocabulary": [
    {"word": "专业英文词汇", "translation": "中文翻译", "context": "简短英文语境解释 (10词以内)"}
  ]
}

规则：
1. summary_zh 必须 ≤100 字中文。
2. key_vocabulary 提取 3-5 个对 AI 开发者有价值的专业词汇。
3. 只返回 JSON，不要包裹在 \`\`\`json 中。`

/**
 * 调用 LLM API 为单篇文章生成中文总结和词汇
 */
async function processArticle(article) {
  if (!article.summary || article.summary.length < 20) {
    console.log(`[AI] Skip article #${article.id} — summary too short`)
    return null
  }

  const content = `Title: ${article.title}\n\nContent: ${article.summary}`

  try {
    const resp = await fetch(`${CONFIG.baseUrl}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${CONFIG.apiKey}`,
      },
      body: JSON.stringify({
        model: CONFIG.model,
        messages: [
          { role: 'system', content: SYSTEM_PROMPT },
          { role: 'user', content }
        ],
        temperature: 0.3,
        max_tokens: 800,
      }),
    })

    if (!resp.ok) {
      const err = await resp.text()
      throw new Error(`HTTP ${resp.status}: ${err.slice(0, 200)}`)
    }

    const data = await resp.json()
    const raw = data.choices?.[0]?.message?.content || ''
    
    // 解析 JSON（处理可能的 markdown 包裹）
    let parsed
    try {
      parsed = JSON.parse(raw)
    } catch {
      // 尝试提取 ```json ... ``` 中的内容
      const match = raw.match(/```(?:json)?\s*([\s\S]*?)\s*```/)
      if (match) {
        parsed = JSON.parse(match[1])
      } else {
        throw new Error('Failed to parse LLM response as JSON')
      }
    }

    return {
      summary_zh: parsed.summary_zh || '',
      key_vocabulary: parsed.key_vocabulary || [],
    }
  } catch (e) {
    console.error(`[AI] Failed to process article #${article.id}:`, e.message)
    return null
  }
}

/**
 * 批量处理所有未总结的文章
 */
export async function processUnprocessed() {
  if (!CONFIG.apiKey) {
    console.log('[AI] No LLM_API_KEY configured — skipping AI processing')
    return 0
  }

  const unprocessed = findUnprocessed(CONFIG.maxPerBatch)
  if (unprocessed.length === 0) {
    console.log('[AI] No unprocessed articles')
    return 0
  }

  console.log(`[AI] Processing ${unprocessed.length} articles...`)
  let done = 0

  for (const article of unprocessed) {
    const result = await processArticle(article)
    if (result) {
      update(article.id, result)
      done++
      console.log(`[AI] ✅ #${article.id} "${article.title.slice(0, 40)}..."`)
    }
    // 速率限制：1 req/s
    await sleep(1200)
  }

  console.log(`[AI] Batch done: ${done}/${unprocessed.length} succeeded`)
  return done
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}
