import { crawlArxiv, crawlGithub, crawlHuggingFace } from './crawlers.js'
import { processUnprocessed } from './ai-processor.js'

export function startScheduler() {
  console.log('Scheduler started')

  async function crawlAll() {
    console.log('🚀 Crawl cycle starting...')
    try { await crawlGithub() } catch (e) { console.error(e) }
    try { await crawlArxiv() } catch (e) { console.error(e) }
    try { await crawlHuggingFace() } catch (e) { console.error(e) }
    console.log('✅ Crawl cycle done')

    // 抓取完成后立即触发 AI 处理
    console.log('🤖 AI processing...')
    try { await processUnprocessed() } catch (e) { console.error(e) }
  }

  // GitHub every hour
  setInterval(async () => {
    try { await crawlGithub() } catch (e) { console.error(e) }
  }, 3_600_000)

  // arXiv every 2 hours
  setInterval(async () => {
    try { await crawlArxiv() } catch (e) { console.error(e) }
  }, 7_200_000)

  // HuggingFace every 4 hours
  setInterval(async () => {
    try { await crawlHuggingFace() } catch (e) { console.error(e) }
  }, 14_400_000)

  // AI processing every 30 minutes
  setInterval(async () => {
    console.log('⏰ AI processing cycle')
    try { await processUnprocessed() } catch (e) { console.error(e) }
  }, 1_800_000)

  // Initial crawl after 5 seconds
  setTimeout(crawlAll, 5_000)
}
