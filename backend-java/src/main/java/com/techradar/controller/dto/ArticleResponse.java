package com.techradar.controller.dto;

import com.techradar.model.Article;
import com.techradar.model.ResourceType;
import com.techradar.model.SourceType;
import com.techradar.model.TechField;

import java.time.LocalDateTime;
import java.util.Set;

public record ArticleResponse(
        Long id,
        String title,
        String summary,
        String url,
        SourceType sourceType,
        String sourceName,
        ResourceType resourceType,
        Set<TechField> techFields,
        String mentionedModels,
        Integer stars,
        Double hotScore,
        String authors,
        LocalDateTime publishedAt,
        String externalId
) {
    public static ArticleResponse from(Article a) {
        return new ArticleResponse(
                a.getId(),
                a.getTitle(),
                a.getSummary(),
                a.getUrl(),
                a.getSourceType(),
                a.getSourceName(),
                a.getResourceType(),
                a.getTechFields(),
                a.getMentionedModels(),
                a.getStars(),
                a.getHotScore(),
                a.getAuthors(),
                a.getPublishedAt(),
                a.getExternalId()
        );
    }
}
