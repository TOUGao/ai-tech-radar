import crypto from 'crypto'
import Core from '@alicloud/pop-core'

const AK_ID = process.env.ALIBABA_ACCESS_KEY_ID || ''
const AK_SECRET = process.env.ALIBABA_ACCESS_KEY_SECRET || ''

let _client = null
function getClient() {
  if (!_client && AK_ID) {
    _client = new Core({
      accessKeyId: AK_ID,
      accessKeySecret: AK_SECRET,
      endpoint: 'https://mt.aliyuncs.com',
      apiVersion: '2018-10-12',
    })
  }
  return _client
}

const cache = new Map()

export async function translateText(text, from = 'auto', to = 'zh') {
  if (!text || !text.trim()) return ''
  if (!AK_ID) return text

  const ck = crypto.createHash('md5').update(from + ':' + to + ':' + text).digest('hex')
  if (cache.has(ck)) return cache.get(ck)

  try {
    const resp = await getClient().request('TranslateGeneral', {
      SourceLanguage: from, TargetLanguage: to, SourceText: text,
      FormatType: 'text', Scene: 'general',
    }, { method: 'POST' })

    const result = resp.Data?.Translated || text
    if (cache.size > 200) cache.delete(cache.keys().next().value)
    cache.set(ck, result)
    return result
  } catch (e) {
    console.error('[TRANSLATE]', String(e).slice(0, 400))
    return text
  }
}

export function isConfigured() { return !!AK_ID }
