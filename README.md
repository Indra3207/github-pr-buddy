# 🛡️ GitHub PR Buddy

**A Chrome Extension powered by Spring Boot Microservices that automatically detects, analyzes, and risk-scores GitHub Pull Requests in real time.**

> _Built as a full-stack learning project demonstrating production-grade microservice architecture, OAuth2 authentication, inter-service communication, and Chrome Extension development._

---

## 📋 Table of Contents

- [Problem Statement](#-problem-statement)
- [Key Features](#-key-features)
- [Architecture Overview](#-architecture-overview)
- [Technology Stack](#-technology-stack)
- [System Design](#-system-design)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [API Documentation](#-api-documentation)
- [Database Schema](#-database-schema)
- [Testing](#-testing)
- [Environment Variables](#-environment-variables)
- [Future Roadmap](#-future-roadmap)
- [License](#-license)
- [Author](#-author)

---

## 🎯 Problem Statement

Code reviews are critical to software quality, but developers often lack quick visibility into the **risk profile** of a pull request before diving into the diff. Large PRs touching sensitive files with no reviews are significantly more likely to introduce bugs.

**GitHub PR Buddy** solves this by providing an **instant risk assessment** directly in the browser while you're viewing any GitHub PR page — no context switching, no manual analysis.

---

## ✨ Key Features

| Feature | Description |
|---|---|
| 🔍 **Auto PR Detection** | Chrome Extension detects when you're viewing a GitHub PR page and extracts owner, repo, and PR number from the URL |
| 📊 **Rule-Based Risk Scoring** | 6 configurable scoring rules evaluate mergeability, diff size, file count, review status, and sensitive file patterns |
| 🏷️ **Risk Levels** | Every PR is classified as `LOW` (0–30), `MEDIUM` (31–60), or `HIGH` (61–100) with transparent reasoning |
| 📝 **AI-Ready Summaries** | Human-readable one-line summaries generated from PR metadata (e.g., "Large PR touching sensitive areas with high risk and no reviews.") |
| 🔐 **GitHub OAuth2 Login** | Secure authentication via GitHub OAuth2 — users log in with their GitHub account |
| 🔑 **Stateless JWT Auth** | JSON Web Tokens for zero-latency request validation at the API Gateway |
| 🌐 **API Gateway** | Single entry point with centralized routing, CORS, and JWT validation |
| 🔄 **Re-Analysis** | Refresh button to re-analyze PRs and capture updated review counts and merge status |
| 💾 **Persistent Storage** | PR analysis results stored in PostgreSQL with upsert-on-reanalyze behavior |
| ❤️ **Health Monitoring** | Spring Boot Actuator health endpoints on every service |

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                      Chrome Extension                           │
│  ┌──────────┐  ┌──────────────┐  ┌────────────────────────────┐│
│  │content.js│→ │background.js │→ │ popup.html / popup.js      ││
│  │(DOM Parse)│  │(API + JWT)   │  │ (UI + State Management)   ││
│  └──────────┘  └──────────────┘  └────────────────────────────┘│
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTPS (JWT in Authorization header)
                           ▼
              ┌────────────────────────┐
              │    API Gateway :8080   │
              │  ┌──────────────────┐  │
              │  │  JwtAuthFilter   │  │
              │  │  (Global Filter) │  │
              │  └──────────────────┘  │
              └─────┬────┬────┬────────┘
                    │    │    │
          ┌─────────┘    │    └──────────┐
          ▼              ▼               ▼
  ┌──────────────┐ ┌──────────────┐ ┌───────────────┐
  │ Auth Service │ │  PR Service  │ │Analysis Service│
  │    :8081     │ │    :8082     │ │     :8083      │
  │              │ │              │ │                │
  │ GitHub OAuth │ │ GitHub API ◄─┤─┤► RiskScorer    │
  │ JWT Generate │ │ PostgreSQL   │ │  SummaryBuilder│
  │ User Mgmt   │ │ OpenFeign ───┼─┤►               │
  └──────┬───────┘ └──────┬───────┘ └────────────────┘
         │                │
         ▼                ▼
  ┌──────────────┐ ┌──────────────┐
  │  PostgreSQL  │ │  PostgreSQL  │
  │  users table │ │  pull_requests│
  └──────────────┘ └──────────────┘
```

---

## 🛠️ Technology Stack

### Backend
| Technology | Purpose |
|---|---|
| **Java 21** | Language |
| **Spring Boot 3.3.5** | Application framework |
| **Spring Cloud Gateway** | API Gateway with reactive routing |
| **Spring Cloud OpenFeign** | Declarative HTTP client for inter-service communication |
| **Spring Data JPA** | Database abstraction layer |
| **Spring Security** | Security framework for auth-service |
| **Spring Boot Actuator** | Health monitoring and metrics |
| **PostgreSQL** | Relational database |
| **JJWT 0.12.6** | JWT generation and validation |
| **Maven** | Build tool (multi-module) |

### Frontend
| Technology | Purpose |
|---|---|
| **Chrome Extension Manifest V3** | Browser extension framework |
| **HTML / CSS / JavaScript** | UI (no framework — lightweight by design) |
| **Chrome Storage API** | JWT persistence |
| **Chrome Messaging API** | Inter-script communication |

### Testing
| Technology | Purpose |
|---|---|
| **JUnit 5** | Test framework |
| **Mockito** | Mocking framework |
| **MockMvc** | Controller testing without a server |
| **H2 Database** | In-memory database for repository tests |
| **JaCoCo** | Code coverage reporting |

---

## 🔄 System Design

### Authentication Flow
```mermaid
sequenceDiagram
    participant Ext as Chrome Extension
    participant GW as API Gateway
    participant Auth as Auth Service
    participant GH as GitHub OAuth

    Ext->>GW: GET /api/auth/login
    GW->>Auth: Forward request
    Auth-->>GW: { loginUrl: "https://github.com/login/oauth/..." }
    GW-->>Ext: Return login URL
    Ext->>GH: Open login URL in browser tab
    GH-->>Auth: Redirect to /api/auth/github/callback?code=xxx
    Auth->>GH: Exchange code for access token (server-to-server)
    GH-->>Auth: Access token
    Auth->>GH: GET /user (fetch profile)
    GH-->>Auth: User profile (login, email, avatar)
    Auth->>Auth: Save/update user in PostgreSQL
    Auth->>Auth: Generate JWT (userId, username, exp)
    Auth-->>Ext: { token: "eyJ...", username: "octocat" }
    Ext->>Ext: Store JWT in chrome.storage
```

### PR Analysis Flow
```mermaid
sequenceDiagram
    participant Ext as Chrome Extension
    participant GW as API Gateway
    participant PR as PR Service
    participant GH as GitHub API
    participant AS as Analysis Service
    participant DB as PostgreSQL

    Ext->>GW: POST /api/pr/analyze (JWT in header)
    GW->>GW: Validate JWT signature
    GW->>PR: Forward request
    PR->>GH: GET /repos/{owner}/{repo}/pulls/{number}
    GH-->>PR: PR metadata (title, state, diff stats)
    PR->>GH: GET /repos/{owner}/{repo}/pulls/{number}/reviews
    GH-->>PR: Review list
    PR->>AS: POST /api/analysis/evaluate (via OpenFeign)
    AS->>AS: RiskScorer.score() → score + reasons
    AS->>AS: SummaryBuilder.buildSummary() → summary
    AS-->>PR: { riskScore: 65, riskLevel: "HIGH", summary: "..." }
    PR->>DB: Save/update pull_requests row
    PR-->>GW: Complete PrAnalysisResponse
    GW-->>Ext: JSON response
    Ext->>Ext: Render risk badge + summary in popup
```

---

## 📂 Project Structure

```
github-pr-buddy/
├── pom.xml                          # Parent POM — version management, JaCoCo
│
├── api-gateway/                     # Spring Cloud Gateway (port 8080)
│   └── src/main/java/.../gateway/
│       ├── config/GatewayConfig.java      # Route definitions
│       ├── filter/JwtAuthFilter.java      # Global JWT validation filter
│       └── security/JwtUtil.java          # JWT signature verification
│
├── auth-service/                    # Authentication Service (port 8081)
│   └── src/main/java/.../auth/
│       ├── config/SecurityConfig.java     # Spring Security configuration
│       ├── controller/AuthController.java # Login, callback, /me, logout
│       ├── dto/                           # AuthResponse, UserResponse, etc.
│       ├── entity/UserEntity.java         # JPA entity → users table
│       ├── repository/UserRepository.java # Spring Data JPA
│       ├── security/JwtUtil.java          # JWT generation
│       └── service/AuthService.java       # OAuth orchestration
│
├── pr-service/                      # PR Analysis Service (port 8082)
│   └── src/main/java/.../pr/
│       ├── client/
│       │   ├── GitHubPrClient.java        # Feign client → GitHub API
│       │   └── AnalysisClient.java        # Feign client → Analysis Service
│       ├── controller/PrController.java   # POST /api/pr/analyze
│       ├── dto/                           # Request/Response DTOs
│       ├── entity/PullRequestEntity.java  # JPA entity → pull_requests table
│       ├── exception/GlobalExceptionHandler.java
│       ├── mapper/PrMapper.java           # Layer-to-layer data conversion
│       ├── repository/PullRequestRepository.java
│       └── service/PrService.java         # Business orchestration
│
├── analysis-service/                # Risk Scoring Service (port 8083)
│   └── src/main/java/.../analysis/
│       ├── controller/AnalysisController.java
│       ├── dto/AnalysisRequest.java, AnalysisResponse.java
│       ├── exception/GlobalExceptionHandler.java
│       └── service/
│           ├── AnalysisService.java       # Orchestrator
│           ├── RiskScorer.java            # 6-rule scoring engine
│           └── SummaryBuilder.java        # Human-readable summary
│
└── extension/                       # Chrome Extension (Manifest V3)
    ├── manifest.json                      # Extension configuration
    ├── content.js                         # DOM parser (extracts PR info)
    ├── background.js                      # Service worker (API calls, JWT)
    ├── popup.html                         # Extension UI
    ├── popup.css                          # Styling
    └── popup.js                           # UI logic
```

---

## 🚀 Getting Started

### Prerequisites

- **Java 21** or later
- **Maven 3.9+** (or use the included `mvnw` wrapper)
- **PostgreSQL 15+**
- **Google Chrome** (for the extension)
- **GitHub OAuth App** (Client ID + Client Secret)

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/github-pr-buddy.git
cd github-pr-buddy
```

### 2. Create PostgreSQL Databases

```sql
CREATE DATABASE prbuddy_auth;
CREATE DATABASE prbuddy_pr;
```

### 3. Create a GitHub OAuth App

1. Go to [GitHub Developer Settings](https://github.com/settings/developers)
2. Click **New OAuth App**
3. Set **Authorization callback URL** to: `http://localhost:8081/api/auth/github/callback`
4. Copy the **Client ID** and generate a **Client Secret**

### 4. Set Environment Variables

```powershell
# PowerShell
$env:GITHUB_CLIENT_ID="your_client_id"
$env:GITHUB_CLIENT_SECRET="your_client_secret"
$env:JWT_SECRET="your-secret-key-at-least-32-characters-long"
$env:GITHUB_TOKEN="ghp_your_personal_access_token"
```

### 5. Start Services (in order)

```bash
# Terminal 1 — API Gateway
./mvnw spring-boot:run -pl api-gateway

# Terminal 2 — Auth Service
./mvnw spring-boot:run -pl auth-service

# Terminal 3 — PR Service
./mvnw spring-boot:run -pl pr-service

# Terminal 4 — Analysis Service
./mvnw spring-boot:run -pl analysis-service
```

### 6. Load the Chrome Extension

1. Open `chrome://extensions/`
2. Enable **Developer mode**
3. Click **Load unpacked**
4. Select the `extension/` folder
5. Navigate to any GitHub PR page

### 7. Verify Health

```bash
curl http://localhost:8080/actuator/health   # Gateway
curl http://localhost:8081/actuator/health   # Auth Service
curl http://localhost:8082/actuator/health   # PR Service
curl http://localhost:8083/actuator/health   # Analysis Service
```

---

## 📡 API Documentation

### Auth Service

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/api/auth/login` | ❌ | Returns GitHub OAuth login URL |
| `GET` | `/api/auth/github/callback?code=xxx` | ❌ | Exchanges OAuth code for JWT |
| `GET` | `/api/auth/me` | ✅ JWT | Returns authenticated user profile |
| `POST` | `/api/auth/logout` | ✅ JWT | Logout confirmation (stateless) |

### PR Service

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/pr/analyze` | ✅ JWT | Analyze a GitHub PR |

**Request Body:**
```json
{
  "owner": "spring-projects",
  "repo": "spring-boot",
  "prNumber": 42
}
```

**Response:**
```json
{
  "id": 1,
  "githubPrId": 12345,
  "prNumber": 42,
  "repoOwner": "spring-projects",
  "repoName": "spring-boot",
  "title": "Fix: Improve startup performance",
  "state": "open",
  "merged": false,
  "reviewCount": 0,
  "mergeabilityState": "dirty",
  "author": "octocat",
  "riskScore": 65,
  "riskLevel": "HIGH",
  "summary": "Large PR touching sensitive areas with high risk and no reviews.",
  "createdAt": "2026-05-20T10:00:00Z",
  "updatedAt": "2026-05-20T15:30:00Z",
  "analyzedAt": "2026-05-20T17:00:00Z"
}
```

### Analysis Service (Internal)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/analysis/evaluate` | ❌ Internal | Evaluate PR risk (called by PR Service via OpenFeign) |

---

## 🗄️ Database Schema

### `users` table (Auth Service)

```
┌─────────────┬──────────┬───────────────────────────┐
│ Column      │ Type     │ Constraint                │
├─────────────┼──────────┼───────────────────────────┤
│ id          │ BIGINT   │ PK, AUTO_INCREMENT        │
│ github_id   │ BIGINT   │ NOT NULL, UNIQUE          │
│ username    │ VARCHAR  │ NOT NULL                  │
│ email       │ VARCHAR  │ nullable                  │
│ avatar_url  │ VARCHAR  │ nullable                  │
│ created_at  │ TIMESTAMP│ NOT NULL                  │
│ updated_at  │ TIMESTAMP│ NOT NULL                  │
└─────────────┴──────────┴───────────────────────────┘
```

### `pull_requests` table (PR Service)

```
┌────────────────────┬──────────┬───────────────────────────────────────┐
│ Column             │ Type     │ Constraint                            │
├────────────────────┼──────────┼───────────────────────────────────────┤
│ id                 │ BIGINT   │ PK, AUTO_INCREMENT                   │
│ github_pr_id       │ BIGINT   │                                      │
│ pr_number          │ INTEGER  │ NOT NULL                             │
│ repo_owner         │ VARCHAR  │ NOT NULL                             │
│ repo_name          │ VARCHAR  │ NOT NULL                             │
│ title              │ VARCHAR  │ NOT NULL                             │
│ state              │ VARCHAR  │ NOT NULL                             │
│ merged             │ BOOLEAN  │ NOT NULL                             │
│ review_count       │ INTEGER  │                                      │
│ mergeability_state │ VARCHAR  │                                      │
│ author             │ VARCHAR  │                                      │
│ summary            │ VARCHAR  │                                      │
│ risk_score         │ INTEGER  │                                      │
│ risk_level         │ VARCHAR  │                                      │
│ created_at         │ TIMESTAMP│                                      │
│ updated_at         │ TIMESTAMP│                                      │
│ merged_at          │ TIMESTAMP│ nullable                             │
│ analyzed_at        │ TIMESTAMP│                                      │
├────────────────────┴──────────┴───────────────────────────────────────┤
│ UNIQUE(repo_owner, repo_name, pr_number)                             │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 🧪 Testing

```bash
# Run all tests
./mvnw clean test

# Run tests for a specific module
./mvnw test -pl analysis-service
./mvnw test -pl pr-service
./mvnw test -pl auth-service

# Generate JaCoCo coverage report
./mvnw clean test jacoco:report
# Reports: {module}/target/site/jacoco/index.html
```

### Test Coverage

| Module | Tests | Coverage |
|---|---|---|
| Analysis Service | `RiskScorerTest`, `SummaryBuilderTest`, `AnalysisServiceTest`, `AnalysisControllerTest` | ~90% |
| PR Service | `PrMapperTest`, `PrServiceTest`, `PrControllerTest`, `PullRequestRepositoryTest` | ~85% |
| Auth Service | `JwtUtilTest` | ~80% |

---

## ⚙️ Environment Variables

| Variable | Required | Description |
|---|---|---|
| `GITHUB_CLIENT_ID` | ✅ | GitHub OAuth App Client ID |
| `GITHUB_CLIENT_SECRET` | ✅ | GitHub OAuth App Client Secret |
| `JWT_SECRET` | ✅ | Minimum 32-character secret for HMAC-SHA256 |
| `GITHUB_TOKEN` | ✅ | GitHub Personal Access Token for API calls |

---

## 🗺️ Future Roadmap

- [ ] **GitHub Webhooks** — Real-time PR event processing instead of on-demand analysis
- [ ] **LLM-Generated Summaries** — Replace rule-based summaries with GPT/Claude-powered analysis
- [ ] **Docker Compose** — One-command startup for the entire stack
- [ ] **CI/CD Pipeline** — GitHub Actions for automated testing and deployment
- [ ] **Slack/Email Notifications** — Alert teams when high-risk PRs are opened
- [ ] **Web Dashboard** — Historical analysis trends and team-level metrics
- [ ] **Redis Caching** — Cache GitHub API responses to reduce rate limit consumption
- [ ] **Resilience4j Circuit Breaker** — Graceful degradation when downstream services fail
- [ ] **Kubernetes Deployment** — Container orchestration for horizontal scaling

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## 👤 Author

Built with ☕ and curiosity as a hands-on learning project to master Spring Boot microservices, OAuth2 authentication, and Chrome Extension development.
