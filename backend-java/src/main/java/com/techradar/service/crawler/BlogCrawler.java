package com.techradar.service.crawler;

import com.techradar.model.Article;
import com.techradar.model.ResourceType;
import com.techradar.model.SourceType;
import com.techradar.model.TechField;
import com.techradar.repo.ArticleRepository;
import com.techradar.service.SearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BlogCrawler {

    private static final Logger log = LoggerFactory.getLogger(BlogCrawler.class);
    private static final Pattern DATE_RFC822 = Pattern.compile(
            "\\d{1,2} [A-Z][a-z]{2} \\d{4} \\d{2}:\\d{2}:\\d{2} [+-]\\d{4}");

    @Value("${crawler.blogs.urls.openai}")
    private String openaiFeed;

    @Value("${crawler.blogs.urls.anthropic}")
    private String anthropicFeed;

    @Value("${crawler.blogs.urls.google-ai}")
    private String googleAiFeed;

    @Value("${crawler.blogs.urls.meta-ai}")
    private String metaAiFeed;

    private final ArticleRepository articleRepo;
    private final SearchService searchService;

    public BlogCrawler(ArticleRepository articleRepo, SearchService searchService) {
        this.articleRepo = articleRepo;
        this.searchService = searchService;
    }

    public List<Article> crawl() {
        List<Article> newArticles = new ArrayList<>();

        Map<String, String> feeds = Map.of(
                "OpenAI", openaiFeed,
                "Anthropic", anthropicFeed,
                "Google Research", googleAiFeed,
                "Meta AI", metaAiFeed
        );

        for (var entry : feeds.entrySet()) {
            try {
                List<Article> fromFeed = crawlFeed(entry.getKey(), entry.getValue());
                newArticles.addAll(fromFeed);
            } catch (Exception e) {
                log.warn("Failed to crawl {} blog: {}", entry.getKey(), e.getMessage());
            }
        }

        if (!newArticles.isEmpty()) {
            searchService.indexArticles(newArticles);
        }
        log.info("Blogs: fetched {} new posts", newArticles.size());
        return newArticles;
    }

    private List<Article> crawlFeed(String blogName, String feedUrl) throws Exception {
        List<Article> newArticles = new ArrayList<>();

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(feedUrl))
                .header("User-Agent", "AI-Tech-Radar/1.0")
                .timeout(java.time.Duration.ofSeconds(20))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        String body = response.body();

        // 处理 Atom 和 RSS 2.0
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new InputSource(new StringReader(body)));

        // Atom: <entry>; RSS 2.0: <item>
        NodeList entries = doc.getElementsByTagName("entry");
        if (entries.getLength() == 0) {
            entries = doc.getElementsByTagName("item");
        }

        for (int i = 0; i < Math.min(entries.getLength(), 15); i++) {
            Element entry = (Element) entries.item(i);

            String title = textOf(entry, "title").trim();
            if (title.isBlank()) continue;

            String link = extractLink(entry);
            String summary = extractSummary(entry);
            String externalId = "blog:" + blogName.toLowerCase().replace(" ", "-") + ":" + hash(title);
            LocalDateTime pubDate = extractDate(entry);

            if (articleRepo.findByExternalId(externalId).isPresent()) continue;

            Set<TechField> techFields = inferTechFields(title, summary);

            Article article = Article.builder()
                    .externalId(externalId)
                    .title(title)
                    .summary(truncate(summary, 2000))
                    .url(link)
                    .sourceType(SourceType.BLOG)
                    .sourceName(blogName)
                    .resourceType(ResourceType.BLOG)
                    .techFields(techFields)
                    .publishedAt(pubDate != null ? pubDate : LocalDateTime.now())
                    .build();
            article.computeHotScore();

            articleRepo.save(article);
            newArticles.add(article);
        }
        return newArticles;
    }

    private String textOf(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() > 0) {
            String text = list.item(0).getTextContent();
            return text != null ? text : "";
        }
        // Try with namespace
        list = parent.getElementsByTagNameNS("*", tagName);
        if (list.getLength() > 0) {
            String text = list.item(0).getTextContent();
            return text != null ? text : "";
        }
        return "";
    }

    private String extractLink(Element entry) {
        // <link href="..."/> (Atom)
        NodeList links = entry.getElementsByTagName("link");
        for (int i = 0; i < links.getLength(); i++) {
            Element linkEl = (Element) links.item(i);
            String href = linkEl.getAttribute("href");
            if (href != null && !href.isBlank()) return href;
        }
        // <link>text</link> (RSS)
        String lt = textOf(entry, "link");
        return lt.isBlank() ? "#" : lt;
    }

    private String extractSummary(Element entry) {
        String summary = textOf(entry, "summary");
        if (summary.isBlank()) summary = textOf(entry, "description");
        if (summary.isBlank()) summary = textOf(entry, "content");
        // Strip HTML tags
        return summary.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private LocalDateTime extractDate(Element entry) {
        String dateStr = textOf(entry, "published");
        if (dateStr.isBlank()) dateStr = textOf(entry, "pubDate");
        if (dateStr.isBlank()) dateStr = textOf(entry, "updated");
        if (dateStr.isBlank()) return null;

        try {
            return ZonedDateTime.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME).toLocalDateTime();
        } catch (Exception e1) {
            try {
                Matcher m = DATE_RFC822.matcher(dateStr);
                if (m.find()) {
                    return ZonedDateTime.parse(m.group(), DateTimeFormatter.ofPattern("d MMM yyyy HH:mm:ss Z")).toLocalDateTime();
                }
            } catch (Exception e2) {
                // fall through
            }
        }
        return null;
    }

    private Set<TechField> inferTechFields(String title, String summary) {
        String text = (title + " " + summary).toLowerCase();
        Set<TechField> fields = new HashSet<>();

        if (text.contains("llm") || text.contains("language model") || text.contains("transformer")
                || text.contains("gpt") || text.contains("claude") || text.contains("gemini"))
            fields.add(TechField.LLM);

        if (text.contains("multimodal") || text.contains("vision") || text.contains("image"))
            fields.add(TechField.MULTIMODAL);

        if (text.contains("diffusion") || text.contains("dall") || text.contains("sora")
                || text.contains("video generat") || text.contains("image generat"))
            fields.add(TechField.DIFFUSION_VIDEO);

        if (text.contains("agent") || text.contains("tool use") || text.contains("function call"))
            fields.add(TechField.AI_AGENT);

        if (text.contains("infrastructure") || text.contains("optimization") || text.contains("scaling")
                || text.contains("training") || text.contains("inference"))
            fields.add(TechField.AI_INFRA);

        if (fields.isEmpty()) fields.add(TechField.LLM);
        return fields;
    }

    private int hash(String s) {
        return Math.abs(s.hashCode());
    }

    private String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 3) + "...";
    }
}
