# ⚡ AI Tech Radar

> 面向 AI 研发人员的垂直搜索与资讯聚合工具 — 聚合 arXiv / GitHub / HuggingFace / 官方博客，毫秒级全文搜索。

[![Stack](https://img.shields.io/badge/stack-Spring%20Boot%203%20%7C%20Vue%203%20%7C%20Meilisearch-brightgreen)](#)
[![License](https://img.shields.io/badge/license-MIT-blue)](#)

---

## 🎯 核心价值

| 痛点 | 解法 |
|---|---|
| AI 信息过载，到处翻找 | **一站式聚合** arXiv、GitHub、HuggingFace、OpenAI/Anthropic/Google/Meta 博客 |
| 传统新闻站留白太多，信息密度低 | **Hacker News 风格列表** — 一眼扫到 20+ 条干货 |
| 搜不到具体模型/技术 | **全文搜索** 标题+摘要+模型名 (GPT-4o, Llama-3, Claude-3.5…) |
| 无法按领域筛选 | **5 大技术标签**: LLM / 多模态 / 文生图视频 / AI Agent / AI Infra |
| 登录注册好烦 | **零登录** — 开箱即用，无用户系统 |

---

## 🏗️ 技术架构

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│   Vue 3      │────▶│  Spring Boot │────▶│   MySQL 8    │
│   Vite       │     │  REST API    │     │   (备份)      │
│   Tailwind   │     │  Scheduled   │     └──────────────┘
└──────────────┘     └──────┬───────┘
                            │
                     ┌──────▼───────┐
                     │  Meilisearch  │
                     │  (全文搜索)    │
                     └──────────────┘
                            ▲
                     ┌──────┴───────┐
                     │  定时爬虫      │
                     │  arXiv API    │
                     │  GitHub API   │
                     │  HF API       │
                     │  RSS/Atom     │
                     └──────────────┘
```

---

## 🚀 快速启动

### 前置条件

- **JDK 17+**
- **Node.js 20+** (前端开发)
- **Docker & Docker Compose** (运行 Meilisearch + MySQL, 或一键全栈)

### 方式一：Docker Compose 一键全栈

```bash
cd ai-tech-radar

# 1. 构建后端 JAR
cd backend && ./mvnw clean package -DskipTests && cd ..

# 2. 启动全部服务 (MySQL + Meilisearch + 后端 + 前端 Nginx)
docker compose up -d --build

# 访问 http://localhost
```

### 方式二：本地开发

```bash
# ── 1. 启动 Meilisearch ──
cd meilisearch && docker compose up -d

# ── 2. 启动后端 (H2 内嵌数据库, 无需 MySQL) ──
cd backend
./mvnw spring-boot:run

# ── 3. 启动前端 ──
cd frontend
npm install
npm run dev

# 访问 http://localhost:3000
```

---

## 📡 API 文档

Base: `http://localhost:8080/api/v1`

### 搜索

```http
POST /api/v1/search
Content-Type: application/json

{
  "keyword": "GPT-4o",
  "resourceType": "PAPER",
  "techFields": ["LLM", "MULTIMODAL"],
  "sortBy": "latest",
  "page": 0,
  "size": 20
}
```

### 分页列表

```http
GET /api/v1/articles?page=0&size=20&sortBy=hot
```

### 元数据

```http
GET /api/v1/meta/resource-types   # ["CODE","PAPER","BLOG","TUTORIAL"]
GET /api/v1/meta/tech-fields      # ["LLM","MULTIMODAL","DIFFUSION_VIDEO","AI_AGENT","AI_INFRA"]
```

---

## 📂 项目结构

```
ai-tech-radar/
├── backend/                        # Spring Boot 后端
│   ├── src/main/java/com/techradar/
│   │   ├── model/                  # Article, ResourceType, TechField, SourceType
│   │   ├── repo/                   # ArticleRepository (JPA)
│   │   ├── service/                # SearchService + crawler/*
│   │   │   └── crawler/            # ArxivCrawler, GithubCrawler, HuggingFaceCrawler, BlogCrawler
│   │   ├── controller/             # ArticleController + DTOs
│   │   ├── config/                 # WebConfig (CORS), MeilisearchConfig
│   │   └── scheduler/              # CrawlScheduler (@Scheduled)
│   ├── pom.xml
│   └── Dockerfile
├── frontend/                       # Vue 3 前端
│   ├── src/
│   │   ├── components/             # SearchBar, TagFilter, SortToggle, NewsCard, NewsList
│   │   ├── views/                  # HomeView
│   │   ├── composables/            # useSearch (搜索状态管理)
│   │   ├── api/                    # Axios client + types
│   │   └── router/                 # Vue Router
│   ├── vite.config.ts
│   └── Dockerfile + nginx.conf
├── meilisearch/
│   └── docker-compose.yml
├── docker-compose.yml              # 全栈一键部署
└── README.md
```

---

## 🔧 配置说明

爬虫频率可在 `application.yml` 中调整：

```yaml
crawler:
  arxiv:
    enabled: true
    categories: cs.CL,cs.CV,cs.AI,cs.LG   # arXiv 分类
    max-results: 50
  github:
    enabled: true
    language: python,javascript,typescript,rust
  huggingface:
    enabled: true
    max-models: 30
  blogs:
    enabled: true
```

生产环境切换 MySQL：修改 `application.yml` 中 `spring.datasource` 为 MySQL 连接串，并激活 `mysql` profile。

---

## 🎨 设计理念

- **高信息密度** — 无大图、无留白，单屏展示 15+ 条条目
- **暗色主题** — 开发者友好，长时间阅读不疲劳
- **直达链接** — 每条下方 [GitHub] / [arXiv] / [原文] 一键跳转
- **零登录** — 无状态 API，无 Cookie，无 Session
- **毫秒级搜索** — Meilisearch 全文索引 + 中文分词

---

## 📄 License

MIT
