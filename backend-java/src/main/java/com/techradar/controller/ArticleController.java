package com.techradar.controller;

import com.meilisearch.sdk.model.SearchResult;
import com.techradar.controller.dto.ArticleResponse;
import com.techradar.controller.dto.PagedResponse;
import com.techradar.controller.dto.SearchRequest;
import com.techradar.model.Article;
import com.techradar.repo.ArticleRepository;
import com.techradar.model.ResourceType;
import com.techradar.model.TechField;
import com.techradar.service.SearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class ArticleController {

    private static final Logger log = LoggerFactory.getLogger(ArticleController.class);

    private final ArticleRepository articleRepo;
    private final SearchService searchService;

    public ArticleController(ArticleRepository articleRepo, SearchService searchService) {
        this.articleRepo = articleRepo;
        this.searchService = searchService;
    }

    // ── 搜索入口 (POST) ──────────────────────────────

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<ArticleResponse>> search(@RequestBody SearchRequest req) {
        // 1) 尝试 Meilisearch
        try {
            String resourceType = req.resourceType() != null ? req.resourceType().name() : null;
            Set<String> techFieldNames = req.techFields() != null
                    ? new HashSet<>(req.techFields().stream().map(Enum::name).toList())
                    : null;

            SearchResult result = searchService.search(
                    req.keyword(), resourceType, techFieldNames,
                    req.sortBy(), req.page(), req.size());

            List<ArticleResponse> list = new ArrayList<>();
            for (var hit : result.getHits()) {
                Long id = Long.valueOf(hit.get("id").toString());
                articleRepo.findById(id).ifPresent(a -> list.add(ArticleResponse.from(a)));
            }

            return ResponseEntity.ok(PagedResponse.of(
                    list, req.page(), req.size(), result.getEstimatedTotalHits()));

        } catch (Exception e) {
            log.warn("Meilisearch unavailable, falling back to DB search: {}", e.getMessage());
        }

        // 2) DB 回退
        Sort sort = req.sortBy().equals("hot")
                ? Sort.by(Sort.Direction.DESC, "hotScore")
                : Sort.by(Sort.Direction.DESC, "publishedAt");
        Pageable pageable = PageRequest.of(req.page(), req.size(), sort);

        Page<Article> page;
        Set<TechField> fields = req.techFields();
        if (fields == null || fields.isEmpty()) fields = null;

        boolean hasKeyword = req.keyword() != null && !req.keyword().isBlank();

        if (hasKeyword) {
            page = articleRepo.searchByKeyword(req.keyword(), pageable);
        } else if (req.resourceType() != null || fields != null) {
            page = articleRepo.findByFilters(req.resourceType(), fields, pageable);
        } else {
            page = articleRepo.findAll(pageable);
        }

        List<ArticleResponse> list = page.getContent().stream()
                .map(ArticleResponse::from)
                .toList();

        return ResponseEntity.ok(PagedResponse.of(list, req.page(), req.size(), page.getTotalElements()));
    }

    // ── 快捷查询 (GET) ────────────────────────────────

    @GetMapping("/articles")
    public ResponseEntity<PagedResponse<ArticleResponse>> listArticles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "latest") String sortBy) {

        Sort sort = sortBy.equals("hot")
                ? Sort.by(Sort.Direction.DESC, "hotScore")
                : Sort.by(Sort.Direction.DESC, "publishedAt");
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Article> result = articleRepo.findAll(pageable);
        List<ArticleResponse> list = result.getContent().stream()
                .map(ArticleResponse::from)
                .toList();

        return ResponseEntity.ok(PagedResponse.of(list, page, size, result.getTotalElements()));
    }

    @GetMapping("/articles/{id}")
    public ResponseEntity<ArticleResponse> getArticle(@PathVariable Long id) {
        return articleRepo.findById(id)
                .map(ArticleResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ── 枚举值查询（前端下拉选项）─────────────────────

    @GetMapping("/meta/resource-types")
    public ResponseEntity<List<String>> getResourceTypes() {
        return ResponseEntity.ok(
                List.of(ResourceType.values()).stream().map(Enum::name).toList()
        );
    }

    @GetMapping("/meta/tech-fields")
    public ResponseEntity<List<String>> getTechFields() {
        return ResponseEntity.ok(
                List.of(TechField.values()).stream().map(Enum::name).toList()
        );
    }

    // ── 健康检查 ─────────────────────────────────────

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
