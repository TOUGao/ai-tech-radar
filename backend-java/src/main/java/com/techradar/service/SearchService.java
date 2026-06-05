package com.techradar.service;

import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.Index;
import com.meilisearch.sdk.SearchRequest;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import com.meilisearch.sdk.model.SearchResult;
import com.meilisearch.sdk.model.TaskInfo;
import com.techradar.model.Article;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final Client client;

    @Value("${meilisearch.index-name}")
    private String indexName;

    public SearchService(Client client) {
        this.client = client;
    }

    // ── 初始化索引 ────────────────────────────────────

    @PostConstruct
    public void initIndex() {
        try {
            Index index = client.getIndex(indexName);
            // 配置可搜索字段
            index.updateSearchableAttributesSettings(new String[]{
                    "title", "summary", "mentionedModels", "authors", "sourceName"
            });
            // 配置可过滤字段
            index.updateFilterableAttributesSettings(new String[]{
                    "resourceType", "sourceType", "techFields", "publishedAt", "stars"
            });
            // 配置排序字段
            index.updateSortableAttributesSettings(new String[]{
                    "publishedAt", "hotScore", "stars"
            });
            log.info("Meilisearch index '{}' initialized", indexName);
        } catch (MeilisearchException e) {
            log.warn("Meilisearch not available at startup — will retry on first sync. Reason: {}", e.getMessage());
        }
    }

    // ── 索引单篇文章 ──────────────────────────────────

    public void indexArticle(Article article) {
        try {
            Index index = client.index(indexName);
            Map<String, Object> doc = toDocument(article);
            index.addDocuments("[" + toJson(doc) + "]", "id");
        } catch (MeilisearchException e) {
            log.error("Failed to index article {}: {}", article.getId(), e.getMessage());
        }
    }

    // ── 批量索引 ───────────────────────────────────────

    public void indexArticles(List<Article> articles) {
        if (articles.isEmpty()) return;
        try {
            Index index = client.index(indexName);
            String json = articles.stream()
                    .map(this::toDocument)
                    .map(this::toJson)
                    .collect(Collectors.joining(",", "[", "]"));
            index.addDocuments(json, "id");
            log.info("Indexed {} articles to Meilisearch", articles.size());
        } catch (MeilisearchException e) {
            log.error("Failed to batch index articles: {}", e.getMessage());
        }
    }

    // ── 删除索引 ───────────────────────────────────────

    public void deleteArticle(Long articleId) {
        try {
            client.index(indexName).deleteDocument(String.valueOf(articleId));
        } catch (MeilisearchException e) {
            log.warn("Failed to delete article {} from Meilisearch: {}", articleId, e.getMessage());
        }
    }

    // ── 全文搜索 ───────────────────────────────────────

    public SearchResult search(String keyword, String resourceType, Set<String> techFields,
                               String sortBy, int page, int size) throws MeilisearchException {
        Index index = client.index(indexName);

        SearchRequest sr = SearchRequest.builder()
                .q(keyword != null ? keyword : "")
                .page(page)
                .hitsPerPage(size)
                .sort(sortBy.equals("hot")
                        ? new String[]{"hotScore:desc"}
                        : new String[]{"publishedAt:desc"})
                .build();

        // 构建过滤条件
        List<String> filters = new ArrayList<>();
        if (resourceType != null && !resourceType.isBlank()) {
            filters.add("resourceType = " + resourceType);
        }
        if (techFields != null && !techFields.isEmpty()) {
            String tfFilter = techFields.stream()
                    .map(tf -> "techFields = " + tf)
                    .collect(Collectors.joining(" OR "));
            filters.add("(" + tfFilter + ")");
        }
        if (!filters.isEmpty()) {
            sr.setFilter(String.join(" AND ", filters));
        }

        return index.search(sr);
    }

    // ── 清空并重建索引 ─────────────────────────────────

    public void rebuildIndex(List<Article> articles) {
        try {
            Index index = client.index(indexName);
            index.deleteAllDocuments();
            indexArticles(articles);
            log.info("Rebuilt Meilisearch index with {} articles", articles.size());
        } catch (MeilisearchException e) {
            log.error("Failed to rebuild index: {}", e.getMessage());
        }
    }

    // ── 内部转换方法 ──────────────────────────────────

    private Map<String, Object> toDocument(Article a) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("id", a.getId().toString());
        doc.put("title", a.getTitle());
        doc.put("summary", a.getSummary() != null ? a.getSummary() : "");
        doc.put("url", a.getUrl() != null ? a.getUrl() : "");
        doc.put("sourceType", a.getSourceType().name());
        doc.put("sourceName", a.getSourceName() != null ? a.getSourceName() : "");
        doc.put("resourceType", a.getResourceType().name());
        doc.put("techFields", a.getTechFields().stream().map(Enum::name).toList());
        doc.put("mentionedModels", a.getMentionedModels() != null ? a.getMentionedModels() : "");
        doc.put("stars", a.getStars() != null ? a.getStars() : 0);
        doc.put("hotScore", a.getHotScore());
        doc.put("authors", a.getAuthors() != null ? a.getAuthors() : "");
        doc.put("publishedAt", a.getPublishedAt().toString());
        doc.put("externalId", a.getExternalId() != null ? a.getExternalId() : "");
        return doc;
    }

    private String toJson(Map<String, Object> doc) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (var entry : doc.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(entry.getKey()).append("\":");
            Object value = entry.getValue();
            if (value instanceof String s) {
                sb.append("\"").append(escape(s)).append("\"");
            } else if (value instanceof Number n) {
                sb.append(n);
            } else if (value instanceof List<?> list) {
                sb.append(list.stream()
                        .map(o -> "\"" + escape(o.toString()) + "\"")
                        .collect(Collectors.joining(",", "[", "]")));
            } else {
                sb.append("\"").append(escape(String.valueOf(value))).append("\"");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
