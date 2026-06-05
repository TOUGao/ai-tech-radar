package com.techradar.controller.dto;

import com.techradar.model.ResourceType;
import com.techradar.model.TechField;

import java.util.Set;

public record SearchRequest(
        String keyword,
        ResourceType resourceType,
        Set<TechField> techFields,
        String sortBy,      // "latest" | "hot"
        int page,           // 0-based
        int size            // page size
) {
    public SearchRequest {
        if (sortBy == null || sortBy.isBlank()) sortBy = "latest";
        if (page < 0) page = 0;
        if (size <= 0 || size > 100) size = 20;
    }
}
