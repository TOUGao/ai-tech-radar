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

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ArxivCrawler {

    private static final Logger log = LoggerFactory.getLogger(ArxivCrawler.class);
    private static final String ARXIV_API = "http://export.arxiv.org/api/query";

    @Value("${crawler.arxiv.categories}")
    private String categories;

    @Value("${crawler.arxiv.max-results}")
    private int maxResults;

    private final ArticleRepository articleRepo;
    private final SearchService searchService;

    public ArxivCrawler(ArticleRepository articleRepo, SearchService searchService) {
        this.articleRepo = articleRepo;
        this.searchService = searchService;
    }

    public List<Article> crawl() {
        List<Article> newArticles = new ArrayList<>();
        try {
            String query = "cat:" + categories + "&sortBy=submittedDate&sortOrder=descending&maxResults=" + maxResults;
            String url = ARXIV_API + "?search_query=" + URLEncoder.encode(query, StandardCharsets.UTF_8);

            HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
            conn.setRequestProperty("User-Agent", "AI-Tech-Radar/1.0");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(conn.getInputStream());

            NodeList entries = doc.getElementsByTagName("entry");
            for (int i = 0; i < entries.getLength(); i++) {
                Element entry = (Element) entries.item(i);
                Article article = parseEntry(entry);
                if (article != null && articleRepo.findByExternalId(article.getExternalId()).isEmpty()) {
                    articleRepo.save(article);
                    newArticles.add(article);
                }
            }
            conn.disconnect();
            log.info("arXiv: fetched {} papers, {} new", entries.getLength(), newArticles.size());
        } catch (Exception e) {
            log.error("arXiv crawl failed: {}", e.getMessage());
        }

        // 同步到 Meilisearch
        if (!newArticles.isEmpty()) {
            searchService.indexArticles(newArticles);
        }
        return newArticles;
    }

    private Article parseEntry(Element entry) {
        try {
            String id = textOf(entry, "id").trim();
            // arXiv ID 格式: http://arxiv.org/abs/2405.xxxxx
            String arxivId = id.contains("/abs/") ? id.substring(id.lastIndexOf("/abs/") + 5) : id;

            String title = textOf(entry, "title").replaceAll("\\s+", " ").trim();
            String summary = textOf(entry, "summary").replaceAll("\\s+", " ").trim();
            String published = textOf(entry, "published");
            LocalDateTime publishedAt = LocalDateTime.parse(published, DateTimeFormatter.ISO_DATE_TIME);

            // 作者
            NodeList authorNodes = entry.getElementsByTagName("author");
            List<String> authors = new ArrayList<>();
            for (int j = 0; j < authorNodes.getLength(); j++) {
                Element ae = (Element) authorNodes.item(j);
                String name = textOf(ae, "name");
                if (name != null) authors.add(name.trim());
            }

            // 分类
            NodeList catNodes = entry.getElementsByTagName("category");
            Set<String> categories = new HashSet<>();
            for (int j = 0; j < catNodes.getLength(); j++) {
                categories.add(((Element) catNodes.item(j)).getAttribute("term"));
            }

            // 技术领域推断
            Set<TechField> techFields = inferTechFields(title, summary, categories);

            // 提取提及模型名
            String models = extractModelNames(title, summary);

            Article article = Article.builder()
                    .externalId("arxiv:" + arxivId)
                    .title(title)
                    .summary(truncate(summary, 2000))
                    .url("https://arxiv.org/abs/" + arxivId)
                    .sourceType(SourceType.ARXIV)
                    .sourceName("arXiv (" + String.join(",", categories) + ")")
                    .resourceType(ResourceType.PAPER)
                    .techFields(techFields)
                    .mentionedModels(models)
                    .authors(String.join(", ", authors.subList(0, Math.min(authors.size(), 10))))
                    .publishedAt(publishedAt)
                    .build();
            article.computeHotScore();
            return article;
        } catch (Exception e) {
            log.debug("Failed to parse arXiv entry: {}", e.getMessage());
            return null;
        }
    }

    private String textOf(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() > 0) {
            return list.item(0).getTextContent();
        }
        return "";
    }

    private Set<TechField> inferTechFields(String title, String summary, Set<String> categories) {
        Set<TechField> fields = new HashSet<>();
        String text = (title + " " + summary).toLowerCase();

        if (text.contains("llm") || text.contains("large language model") || text.contains("transformer")
                || text.contains("gpt") || text.contains("llama") || text.contains("language model"))
            fields.add(TechField.LLM);

        if (text.contains("multimodal") || text.contains("vision-language") || text.contains("image text")
                || text.contains("visual question") || text.contains("text-to-image"))
            fields.add(TechField.MULTIMODAL);

        if (text.contains("diffusion") || text.contains("generative adversarial") || text.contains("gan")
                || text.contains("text-to-video") || text.contains("image generation")
                || text.contains("stable diffusion") || text.contains("dall"))
            fields.add(TechField.DIFFUSION_VIDEO);

        if (text.contains("agent") || text.contains("tool use") || text.contains("function call")
                || text.contains("autonomous") || text.contains("multi-agent"))
            fields.add(TechField.AI_AGENT);

        if (text.contains("inference optim") || text.contains("quantization") || text.contains("fine-tun")
                || text.contains("gpu") || text.contains("tpu") || text.contains("latency")
                || text.contains("throughput") || text.contains("distributed training")
                || text.contains("mixture of expert"))
            fields.add(TechField.AI_INFRA);

        // 如果没有匹配到任何领域，默认 LLM
        if (fields.isEmpty()) fields.add(TechField.LLM);
        return fields;
    }

    private String extractModelNames(String title, String summary) {
        String text = title + " " + summary;
        List<String> found = new ArrayList<>();
        String[] knownModels = {
                "GPT-4o", "GPT-4", "GPT-3.5", "GPT-5",
                "Claude-3.5", "Claude-3", "Claude-4",
                "Llama-3", "Llama-4", "Llama-2",
                "Gemini", "Gemma", "Grok",
                "Mistral", "Mixtral", "Qwen", "DeepSeek",
                "Stable Diffusion", "DALL-E", "Midjourney",
                "Sora", "o1", "o3", "Phi-3"
        };
        for (String m : knownModels) {
            if (text.contains(m.toLowerCase())) found.add(m);
        }
        return found.isEmpty() ? null : String.join(",", found);
    }

    private String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 3) + "...";
    }
}
