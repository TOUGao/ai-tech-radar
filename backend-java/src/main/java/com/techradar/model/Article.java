package com.techradar.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "articles", indexes = {
    @Index(name = "idx_articles_source_type", columnList = "sourceType"),
    @Index(name = "idx_articles_resource_type", columnList = "resourceType"),
    @Index(name = "idx_articles_published_at", columnList = "publishedAt"),
    @Index(name = "idx_articles_external_id", columnList = "externalId", unique = false)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(onlyExplicitlyIncluded = true)
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 外部唯一标识（如 arXiv ID、GitHub repo full_name）用于去重 */
    @Column(length = 500)
    private String externalId;

    @ToString.Include
    @NotBlank
    @Column(nullable = false, length = 500)
    private String title;

    /** Markdown 格式摘要 */
    @ToString.Include
    @Column(columnDefinition = "TEXT")
    private String summary;

    /** 原始链接 */
    @Column(length = 2048)
    private String url;

    /** 数据来源平台 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SourceType sourceType;

    /** 来源名称（如 "OpenAI", "arXiv cs.CL"） */
    @Column(length = 200)
    private String sourceName;

    /** 资源类型 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceType resourceType;

    /** 技术领域标签 */
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "article_tech_fields",
            joinColumns = @JoinColumn(name = "article_id"))
    @Column(name = "tech_field", length = 30)
    @Builder.Default
    private Set<TechField> techFields = new HashSet<>();

    /** 提及的模型名（逗号分隔），如 "GPT-4o,Llama-3,Claude-3.5" */
    @Column(length = 1000)
    private String mentionedModels;

    /** GitHub Stars (仅 sourceType=GITHUB 时有值) */
    private Integer stars;

    /** GitHub 前日 Stars (用于计算增长率) */
    private Integer previousStars;

    /** 热度分数 (综合计算) */
    @Builder.Default
    private Double hotScore = 0.0;

    /** 原文发布时间 */
    @Column(nullable = false)
    private LocalDateTime publishedAt;

    /** 作者/机构 */
    @Column(length = 1000)
    private String authors;

    /** 抓取时间 */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime crawledAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ── 辅助方法 ──────────────────────────────────────

    public void addTechField(TechField field) {
        this.techFields.add(field);
    }

    /** 计算热度分数 */
    public void computeHotScore() {
        double score = 0.0;
        // GitHub Star 增长贡献
        if (stars != null && stars > 0) {
            score += Math.log10(stars + 1) * 2;
        }
        if (previousStars != null && previousStars > 0 && stars != null) {
            double growth = (double) (stars - previousStars) / previousStars;
            score += growth * 10;
        }
        // 时间衰减：越新越高
        long hoursAgo = java.time.Duration.between(publishedAt, LocalDateTime.now()).toHours();
        score += Math.max(0, 48 - hoursAgo) * 0.5;
        this.hotScore = score;
    }
}
