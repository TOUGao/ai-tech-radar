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
public class HuggingFaceCrawler {

    private static final Logger log = LoggerFactory.getLogger(HuggingFaceCrawler.class);
    private static final String HF_API = "https://huggingface.co/api/models";

    @Value("${crawler.huggingface.max-models}")
    private int maxModels;

    private final ArticleRepository articleRepo;
    private final SearchService searchService;
    private final ObjectMapper objectMapper;

    public HuggingFaceCrawler(ArticleRepository articleRepo, SearchService searchService, ObjectMapper objectMapper) {
        this.articleRepo = articleRepo;
        this.searchService = searchService;
        this.objectMapper = objectMapper;
    }

    public List<Article> crawl() {
        List<Article> newArticles = new ArrayList<>();
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(HF_API + "?sort=downloads&direction=-1&limit=" + maxModels + "&filter=text-generation,image-text-to-text,automatic-speech-recognition,text-to-image,text-to-video"))
                    .header("User-Agent", "AI-Tech-Radar/1.0")
                    .timeout(java.time.Duration.ofSeconds(20))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode items = objectMapper.readTree(response.body());

            if (items != null && items.isArray()) {
                for (JsonNode item : items) {
                    String modelId = item.get("id").asText();
                    if (articleRepo.findByExternalId("hf:" + modelId).isPresent()) continue;

                    String pipelineTag = item.has("pipeline_tag") && !item.get("pipeline_tag").isNull()
                            ? item.get("pipeline_tag").asText() : "";
                    int downloads = item.has("downloads") ? item.get("downloads").asInt() : 0;
                    int likes = item.has("likes") ? item.get("likes").asInt() : 0;
                    String author = item.has("author") && !item.get("author").isNull()
                            ? item.get("author").asText() : "Hugging Face";

                    // Tags
                    JsonNode tags = item.get("tags");
                    List<String> tagList = new ArrayList<>();
                    if (tags != null && tags.isArray()) {
                        tags.forEach(t -> tagList.add(t.asText()));
                    }

                    String description = pipelineTag;
                    if (!tagList.isEmpty()) {
                        description += " | Tags: " + String.join(", ", tagList.subList(0, Math.min(tagList.size(), 10)));
                    }

                    Set<TechField> techFields = inferTechFields(modelId, description, tagList);

                    Article article = Article.builder()
                            .externalId("hf:" + modelId)
                            .title(modelId)
                            .summary(description)
                            .url("https://huggingface.co/" + modelId)
                            .sourceType(SourceType.HUGGINGFACE)
                            .sourceName("Hugging Face")
                            .resourceType(ResourceType.CODE)
                            .techFields(techFields)
                            .stars(downloads / 100) // 下载量归一化
                            .authors(author)
                            .publishedAt(LocalDateTime.now())
                            .build();
                    article.computeHotScore();

                    articleRepo.save(article);
                    newArticles.add(article);
                }
            }
            log.info("HuggingFace: fetched {} models, {} new", items != null ? items.size() : 0, newArticles.size());
        } catch (Exception e) {
            log.error("HuggingFace crawl failed: {}", e.getMessage());
        }

        if (!newArticles.isEmpty()) {
            searchService.indexArticles(newArticles);
        }
        return newArticles;
    }

    private Set<TechField> inferTechFields(String modelId, String description, List<String> tags) {
        Set<TechField> fields = new HashSet<>();
        String text = (modelId + " " + description + " " + String.join(" ", tags)).toLowerCase();

        if (text.contains("text-generat") || text.contains("llm") || text.contains("language-model")
                || text.contains("causal-lm") || text.contains("chat"))
            fields.add(TechField.LLM);

        if (text.contains("multimodal") || text.contains("vision") || text.contains("image-text")
                || text.contains("visual"))
            fields.add(TechField.MULTIMODAL);

        if (text.contains("diffusion") || text.contains("text-to-image") || text.contains("text-to-video")
                || text.contains("image-generat") || text.contains("video"))
            fields.add(TechField.DIFFUSION_VIDEO);

        if (text.contains("agent") || text.contains("tool") || text.contains("function-call"))
            fields.add(TechField.AI_AGENT);

        if (text.contains("quantiz") || text.contains("fine-tun") || text.contains("lora")
                || text.contains("inference-optim"))
            fields.add(TechField.AI_INFRA);

        if (fields.isEmpty()) fields.add(TechField.LLM);
        return fields;
    }
}
