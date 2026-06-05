package com.techradar.repo;

import com.techradar.model.Article;
import com.techradar.model.ResourceType;
import com.techradar.model.SourceType;
import com.techradar.model.TechField;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {

    /** 按外部 ID 查重 */
    Optional<Article> findByExternalId(String externalId);

    /** 按源类型分页（最新优先） */
    Page<Article> findBySourceTypeOrderByPublishedAtDesc(SourceType sourceType, Pageable pageable);

    /** 按资源类型分页 */
    Page<Article> findByResourceTypeOrderByPublishedAtDesc(ResourceType resourceType, Pageable pageable);

    /** 按技术领域筛选 */
    @Query("SELECT DISTINCT a FROM Article a JOIN a.techFields tf WHERE tf IN :fields ORDER BY a.publishedAt DESC")
    Page<Article> findByTechFieldsIn(@Param("fields") Set<TechField> fields, Pageable pageable);

    /** 多条件组合：资源类型 + 技术领域 */
    @Query("SELECT DISTINCT a FROM Article a JOIN a.techFields tf " +
           "WHERE (:resourceType IS NULL OR a.resourceType = :resourceType) " +
           "AND (:fields IS NULL OR tf IN :fields) " +
           "ORDER BY a.publishedAt DESC")
    Page<Article> findByFilters(
            @Param("resourceType") ResourceType resourceType,
            @Param("fields") Set<TechField> fields,
            Pageable pageable);

    /** 全文关键词搜索（数据库级别，用于 Meilisearch 同步前的基础查询） */
    @Query("SELECT a FROM Article a WHERE " +
           "LOWER(a.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.summary) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.mentionedModels) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY a.publishedAt DESC")
    Page<Article> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    /** 获取最近 N 小时内抓取的文章 */
    List<Article> findByCrawledAtAfter(LocalDateTime after);

    /** 按热度降序 */
    Page<Article> findAllByOrderByHotScoreDesc(Pageable pageable);
}
