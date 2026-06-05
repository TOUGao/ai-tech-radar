package com.techradar.scheduler;

import com.techradar.service.crawler.ArxivCrawler;
import com.techradar.service.crawler.BlogCrawler;
import com.techradar.service.crawler.GithubCrawler;
import com.techradar.service.crawler.HuggingFaceCrawler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "crawler.arXiv.enabled", havingValue = "true", matchIfMissing = true)
public class CrawlScheduler {

    private static final Logger log = LoggerFactory.getLogger(CrawlScheduler.class);

    private final ArxivCrawler arxivCrawler;
    private final GithubCrawler githubCrawler;
    private final HuggingFaceCrawler huggingFaceCrawler;
    private final BlogCrawler blogCrawler;

    public CrawlScheduler(ArxivCrawler arxivCrawler, GithubCrawler githubCrawler,
                          HuggingFaceCrawler huggingFaceCrawler, BlogCrawler blogCrawler) {
        this.arxivCrawler = arxivCrawler;
        this.githubCrawler = githubCrawler;
        this.huggingFaceCrawler = huggingFaceCrawler;
        this.blogCrawler = blogCrawler;
    }

    /** GitHub Trending: 每小时一次 */
    @Scheduled(fixedDelay = 3_600_000, initialDelay = 10_000)
    public void crawlGithub() {
        log.info("⏰ GitHub crawl triggered");
        try {
            githubCrawler.crawl();
        } catch (Exception e) {
            log.error("GitHub crawl error: {}", e.getMessage());
        }
    }

    /** arXiv: 每 2 小时一次 */
    @Scheduled(fixedDelay = 7_200_000, initialDelay = 30_000)
    public void crawlArxiv() {
        log.info("⏰ arXiv crawl triggered");
        try {
            arxivCrawler.crawl();
        } catch (Exception e) {
            log.error("arXiv crawl error: {}", e.getMessage());
        }
    }

    /** Hugging Face: 每 4 小时一次 */
    @Scheduled(fixedDelay = 14_400_000, initialDelay = 60_000)
    public void crawlHuggingFace() {
        log.info("⏰ HuggingFace crawl triggered");
        try {
            huggingFaceCrawler.crawl();
        } catch (Exception e) {
            log.error("HuggingFace crawl error: {}", e.getMessage());
        }
    }

    /** 官方博客: 每 6 小时一次 */
    @Scheduled(fixedDelay = 21_600_000, initialDelay = 120_000)
    public void crawlBlogs() {
        log.info("⏰ Blog crawl triggered");
        try {
            blogCrawler.crawl();
        } catch (Exception e) {
            log.error("Blog crawl error: {}", e.getMessage());
        }
    }
}
