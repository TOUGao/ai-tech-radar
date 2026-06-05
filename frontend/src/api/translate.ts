import client from './client'

export async function translateText(
  text: string,
  from: string = 'auto',
  to: string = 'zh'
): Promise<string> {
  try {
    const { data } = await client.post('/translate', { text, from, to })
    return data.translated || text
  } catch {
    return text
  }
}
