-- MySQL Schema for AI Tech Radar
-- 生产环境使用；开发环境使用 H2 自动 DDL

CREATE DATABASE IF NOT EXISTS techradar CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE techradar;

CREATE TABLE IF NOT EXISTS articles (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    external_id     VARCHAR(500),
    title           VARCHAR(500) NOT NULL,
    summary         TEXT,
    url             VARCHAR(2048),
    source_type     VARCHAR(20) NOT NULL,
    source_name     VARCHAR(200),
    resource_type   VARCHAR(20) NOT NULL,
    mentioned_models VARCHAR(1000),
    stars           INT,
    previous_stars  INT,
    hot_score       DOUBLE DEFAULT 0,
    authors         VARCHAR(1000),
    published_at    DATETIME NOT NULL,
    crawled_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_source_type (source_type),
    INDEX idx_resource_type (resource_type),
    INDEX idx_published_at (published_at),
    INDEX idx_hot_score (hot_score),
    INDEX idx_external_id (external_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS article_tech_fields (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id  BIGINT NOT NULL,
    tech_field  VARCHAR(30) NOT NULL,
    FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    INDEX idx_article_tech (article_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
