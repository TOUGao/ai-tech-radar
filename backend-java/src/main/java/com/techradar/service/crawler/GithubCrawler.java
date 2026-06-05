package com.techradar.service.crawler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class GithubCrawler {

    private static final Logger log = LoggerFactory.getLogger(GithubCrawler.class);
    private static final String GITHUB_API = "https://api.github.com/search/repositories";

    @Value("${crawler.github.language}")
    private String language;

    private final ArticleRepository articleRepo;
    private final SearchService searchService;
    private final ObjectMapper objectMapper;

    public GithubCrawler(ArticleRepository articleRepo, SearchService searchService, ObjectMapper objectMapper) {
        this.articleRepo = articleRepo;
        this.searchService = searchService;
        this.objectMapper = objectMapper;
    }

    public List<Article> crawl() {
        List<Article> newArticles = new ArrayList<>();
        try {
            String query = "topic:machine-learning+OR+topic:deep-learning+OR+topic:llm+OR+topic:generative-ai"
                    + "+language:" + language
                    + "&sort=stars&order=desc&per_page=30";

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GITHUB_API + "?q=" + query))
                    .header("Accept", "application/vnd.github.v3+json")
                    .header("User-Agent", "AI-Tech-Radar/1.0")
                    .timeout(java.time.Duration.ofSeconds(15))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode items = root.get("items");

            if (items != null && items.isArray()) {
                for (JsonNode item : items) {
                    String fullName = item.get("full_name").asText();
                    if (articleRepo.findByExternalId("github:" + fullName).isPresent()) continue;

                    String description = item.has("description") && !item.get("description").isNull()
                            ? item.get("description").asText() : "";
                    String language = item.has("language") && !item.get("language").isNull()
                            ? item.get("language").asText() : "";
                    int stars = item.get("stargazers_count").asInt();
                    String htmlUrl = item.get("html_url").asText();
                    String pushedAt = item.get("pushed_at").asText();

                    // 推断技术领域
                    Set<TechField> techFields = inferTechFields(fullName, description, item);

                    Article article = Article.builder()
                            .externalId("github:" + fullName)
                            .title(fullName + (language.isEmpty() ? "" : " [" + language + "]"))
                            .summary(description)
                            .url(htmlUrl)
                            .sourceType(SourceType.GITHUB)
                            .sourceName("GitHub")
                            .resourceType(ResourceType.CODE)
                            .techFields(techFields)
                            .stars(stars)
                            .previousStars(stars)  // 首次抓取时同等
                            .publishedAt(parseDate(pushedAt))
                            .build();
                    article.computeHotScore();

                    articleRepo.save(article);
                    newArticles.add(article);
                }
            }
            log.info("GitHub: fetched {} repos, {} new", items != null ? items.size() : 0, newArticles.size());
        } catch (Exception e) {
            log.error("GitHub crawl failed: {}", e.getMessage());
        }

        if (!newArticles.isEmpty()) {
            searchService.indexArticles(newArticles);
        }
        return newArticles;
    }

    private Set<TechField> inferTechFields(String fullName, String description, JsonNode item) {
        Set<TechField> fields = new HashSet<>();
        String text = (fullName + " " + description).toLowerCase();

        // 读取 topics
        StringBuilder topicsStr = new StringBuilder();
        JsonNode topics = item.get("topics");
        if (topics != null && topics.isArray()) {
            topics.forEach(t -> topicsStr.append(t.asText()).append(" "));
        }
        text += " " + topicsStr.toString();

        if (text.contains("llm") || text.contains("language-model") || text.contains("transformer")
                || text.contains("gpt") || text.contains("chat"))
            fields.add(TechField.LLM);

        if (text.contains("multimodal") || text.contains("vision") || text.contains("image-text")
                || text.contains("vl"))
            fields.add(TechField.MULTIMODAL);

        if (text.contains("diffusion") || text.contains("gan") || text.contains("image-generat")
                || text.contains("video-generat") || text.contains("stable-diffusion"))
            fields.add(TechField.DIFFUSION_VIDEO);

        if (text.contains("agent") || text.contains("autonomous") || text.contains("multi-agent")
                || text.contains("tool-call"))
            fields.add(TechField.AI_AGENT);

        if (text.contains("inference") || text.contains("quantiz") || text.contains("fine-tun")
                || text.contains("gpu") || text.contains("distributed") || text.contains("deploy"))
            fields.add(TechField.AI_INFRA);

        if (fields.isEmpty()) fields.add(TechField.LLM);
        return fields;
    }

    private LocalDateTime parseDate(String dateStr) {
        try {
            return LocalDateTime.parse(dateStr.replace("T", " ").substring(0, 19),
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }
}
