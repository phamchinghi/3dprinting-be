# CLAUDE.md – TiNi 3D Store · Backend

> REST API backend cho **TiNi 3D Store** (storefront `../3dprinting_ui` · admin `../3dprinting_admin`).

**Tradeoff:** These guidelines bias toward caution and correctness over speed. For trivial tasks, use judgment. For anything that touches business logic or security, follow every rule.

Legend: ✅ Done · 🔄 In Progress · ❌ Pending

---

# 🎯 PROJECT CONTEXT

| Field | Value |
|---|---|
| Project | TiNi 3D Store — Backend API |
| Port | **8081** (`./mvnw spring-boot:run`) |
| Stack | **Java 17+ · Spring Boot 3.3+ · PostgreSQL 15+** |
| Architecture | Monolithic Spring Boot (Phase 1–4); Microservices only if Phase 5 warranted |
| Auth | JWT (access 15 min · refresh 7 days) + OAuth2 (Google, Facebook) + Phone OTP |
| Database | PostgreSQL — schema at `../database/01_ddl.sql`; seed at `../database/02_dml.sql` |
| Migration | Flyway — `src/main/resources/db/migration/V{n}__{desc}.sql` |
| Cache | Redis — product catalog, OTP storage, rate limiting |
| API Docs | `http://localhost:8081/swagger-ui.html` (springdoc-openapi 2) |

---

# 🏗️ ARCHITECTURE

## Overview

```
Browser (React SPA)
      │
      ▼
 Nginx (80/443)
  ├── /api/*  ──────────► Spring Boot (8080)
  │                            │
  │               ┌────────────┼─────────────┐
  │               ▼            ▼              ▼
  │          PostgreSQL       Redis          MinIO
  │          (data)           (cache/OTP)    (files/video)
  │
  ├── /admin/* ──► React Admin (static)
  └── /*       ──► React UI (static)
```

## Layered Flow (MANDATORY — every feature)

```
Controller  →  Service  →  Repository  →  DB
    ↑               ↑
  DTO (in)       DTO (out)   via MapStruct
```

## Business Flow (CRITICAL — ALL logic MUST follow)

```
1. INITIALIZE  – load entities, build context
2. VALIDATE    – business rules, existence checks, ownership
3. UPDATE      – mutate state in memory (NO DB write yet)
4. COMMIT      – persist to DB, then fire events/cache updates
```

---

# 🗂️ PROJECT STRUCTURE

```
src/main/java/com/tini3d/
 ├── Application.java
 ├── config/
 │    ├── JpaConfig.java             ✅ @EnableJpaAuditing + AuditorAware reads JWT SecurityContext
 │    ├── SecurityConfig.java        ✅ JWT filter chain + role-based URL authorization + JSON 401/403
 │    ├── JwtAuthFilter.java         ✅ OncePerRequestFilter — validates Bearer token, sets Authentication
 │    └── OpenApiConfig.java         ✅ Swagger UI + Bearer JWT scheme
 ├── common/
 │    ├── entity/
 │    │    └── BaseEntity.java        createdAt · updatedAt · createdBy · updatedBy
 │    ├── enums/
 │    │    ├── UserProvider.java      GOOGLE · FACEBOOK · PHONE · EMAIL
 │    │    ├── AccountStatus.java     ACTIVE · INACTIVE
 │    │    ├── AdminRole.java         ADMIN · SUPERADMIN
 │    │    ├── ProductBadge.java      NEW · SALE · HOT
 │    │    ├── OrderStatus.java       PENDING · CONFIRMED · SHIPPED · DELIVERED · CANCELLED
 │    │    └── PaymentMethod.java     COD · BANK · EWALLET
 │    ├── converter/                  AttributeConverter per enum (autoApply=true, handles UPPER↔lower)
 │    │    ├── UserProviderConverter.java
 │    │    ├── AccountStatusConverter.java
 │    │    ├── AdminRoleConverter.java
 │    │    ├── ProductBadgeConverter.java
 │    │    ├── OrderStatusConverter.java
 │    │    └── PaymentMethodConverter.java
 │    ├── exception/
 │    │    ├── ErrorCode.java          ✅ enum — 20 error codes, HTTP status + message
 │    │    ├── AppException.java       ✅ extends RuntimeException, carries ErrorCode
 │    │    └── GlobalExceptionHandler.java ✅ @RestControllerAdvice — 5 exception types
 │    ├── response/
 │    │    ├── ApiResponse.java        ✅ generic wrapper: status · message · data
 │    │    └── PageResponse.java       ✅ paginated wrapper: items · page · size · total
 │    └── util/
 │         ├── JwtUtil.java            ✅ generateAccessToken · parseClaims · isValid (HS256)
 │         └── SecurityUtil.java       ✅ currentUserId() — extracts UUID from SecurityContext
 ├── module/
 │    ├── auth/                       ✅
 │    │    ├── controller/AuthController.java  ✅ /api/auth/** + /api/admin/auth/**
 │    │    ├── service/AuthService.java        ✅ interface
 │    │    ├── service/impl/AuthServiceImpl.java ✅ register · login · adminLogin · refresh · logout
 │    │    └── dto/                            ✅ RegisterRequest · LoginRequest · AdminLoginRequest
 │    │                                           RefreshTokenRequest · AuthResponse
 │    ├── admin/
 │    │    ├── entity/AdminUser.java   ✅ maps → admin_users
 │    │    └── repository/AdminUserRepository.java ✅
 │    ├── user/                       ✅ P1-3
 │    │    ├── controller/UserController.java       ✅ /api/users/me · /api/users/me/password
 │    │    ├── controller/AdminUserController.java  ✅ /api/admin/users — CRUD + status
 │    │    ├── service/UserService.java             ✅ interface (7 methods)
 │    │    ├── service/impl/UserServiceImpl.java    ✅ self-service + admin ops, 4-step flow
 │    │    ├── mapper/UserMapper.java               ✅ MapStruct → UserResponse
 │    │    ├── dto/UserResponse.java                ✅ id · name · email · phone · status · …
 │    │    ├── dto/UpdateUserRequest.java           ✅ partial update (name · phone · avatarUrl)
 │    │    ├── dto/ChangePasswordRequest.java       ✅ currentPassword · newPassword
 │    │    ├── dto/UpdateUserStatusRequest.java     ✅ status (ACTIVE / INACTIVE)
 │    │    ├── entity/User.java                     ✅ maps → users (+ passwordHash from P1-2)
 │    │    └── repository/UserRepository.java       ✅ findByEmail · existsByEmail/Phone · search
 │    ├── category/                       ✅ P1-4
 │    │    ├── controller/CategoryController.java        ✅ /api/categories — public read
 │    │    ├── controller/AdminCategoryController.java   ✅ /api/admin/categories — CRUD
 │    │    ├── service/CategoryService.java              ✅ interface (5 methods)
 │    │    ├── service/impl/CategoryServiceImpl.java     ✅ 4-step flow + delete guard
 │    │    ├── mapper/CategoryMapper.java                ✅ MapStruct (componentModel="spring")
 │    │    ├── dto/CategoryResponse.java                 ✅ id · slug · nameVi/En · iconEmoji · …
 │    │    ├── dto/CreateCategoryRequest.java            ✅ slug regex + validation
 │    │    ├── dto/UpdateCategoryRequest.java            ✅ partial update; slug immutable
 │    │    ├── entity/Category.java                      ✅ maps → categories
 │    │    └── repository/CategoryRepository.java        ✅ findBySlug · existsBySlug · sorted list
 │    ├── product/
 │    │    ├── entity/Product.java     ✅ maps → products
 │    │    └── entity/ProductTag.java  ✅ maps → product_tags
 │    ├── blog/
 │    │    ├── entity/BlogCategory.java ✅ maps → blog_categories
 │    │    └── entity/BlogPost.java     ✅ maps → blog_posts
 │    ├── order/
 │    │    ├── entity/Order.java        ✅ maps → orders
 │    │    ├── entity/OrderShipping.java ✅ maps → order_shipping
 │    │    └── entity/OrderItem.java    ✅ maps → order_items
 │    └── dashboard/                   controller · service (stats)                      ❌
 └── Application.java
src/main/resources/
 ├── application.yml                  ✅ base config (ddl-auto:none, Flyway, Redis, JWT)
 ├── application-dev.yml              ✅ local: localhost DB/Redis, SQL logging
 ├── application-prod.yml             ✅ prod: env vars (DB, Redis, JWT_SECRET)
 └── db/migration/
      ├── V1__init.sql                ✅ schema (copy of ../database/01_ddl.sql)
      ├── V2__seed.sql                ✅ seed data (copy of ../database/02_dml.sql, no BEGIN/COMMIT)
      └── V3__add_user_password_hash.sql ✅ ADD COLUMN password_hash; DROP FK on users audit cols
```

---

# 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them — don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

**🔧 Project-Specific Alignment**
- Always confirm: feature scope (User / Product / Order...) and API behavior (CRUD vs business flow).
- If a simpler architecture than required is proposed → reject (must follow defined architecture).
- System architecture is Monolithic Spring Boot (current phase) → **do NOT propose microservices** unless Phase 5 is explicitly reached.

---

# 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 500 lines and it could be 300, rewrite it.

Ask yourself: *"Would a senior engineer say this is overcomplicated?"* If yes, simplify.

**🔧 Project-Specific Alignment**

DO NOT:
- Add layers beyond `Controller → Service → Repository`
- Add unnecessary design patterns
- Introduce Kafka, Elasticsearch prematurely (only Phase 5)

MUST:
- Use DTO + MapStruct (no manual mapping)
- Use feature-based package structure **only** (`module/{feature}/{layer}`)

PREFER:
- PostgreSQL FTS over Elasticsearch (Phases 1–4)
- Spring Events over Kafka (Phases 1–4)

---

# 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it — don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that **your** changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: *every changed line should trace directly to the user's request.*

**🔧 Project-Specific Alignment**
- When modifying backend: do NOT change unrelated modules.
- Only modify the feature/module requested.
- If adding a dependency: must match the defined tech stack in this file.

---

# 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

**🔧 Mandatory Success Criteria (Backend)**

Every feature MUST satisfy:
1. Follows 4-step business flow: `INITIALIZE → VALIDATE → UPDATE → COMMIT`
2. Architecture: Controller has NO logic · Service has ALL logic · Repository handles DB only
3. DTO validation annotations present on Request DTOs
4. `DTO ↔ Mapper ↔ Entity` via MapStruct only
5. JWT applied where required; role-based authorization respected
6. After COMMIT: DB updated → Spring Events fired (where applicable) → Redis cache updated (where applicable)

---

# 5. Implementation Rules ❗

**Strict — never break these:**

```
✗ DO NOT skip the 4-step business flow
✗ DO NOT put business logic in Controller
✗ DO NOT return Entity directly — always use Response DTO
✗ DO NOT use field injection (@Autowired on fields) — constructor injection only
✗ DO NOT write manual DTO↔Entity mapping — MapStruct only
✗ DO NOT bypass input validation
✗ DO NOT add layers beyond Controller → Service → Repository
✗ DO NOT introduce Kafka / Elasticsearch before Phase 5
✗ DO NOT propose Microservices unless Phase 5 is explicitly reached
```

**Controller** — RESTful only; no business logic; inject Service interface; always return `ApiResponse<T>`.

**Service** — Interface + `Impl` in `service/impl/`; ALL business logic lives here.

**Repository** — Extend `JpaRepository<Entity, UUID>`; custom queries via `@Query` (JPQL) or QueryDSL.

**Entity** — Extend `BaseEntity`; UUID PK via `@GeneratedValue(strategy = GenerationType.UUID)`.

**DTO** — Separate `XxxRequest` / `XxxResponse`; validation annotations required on Request.

**Mapper** — MapStruct `@Mapper(componentModel = "spring")` — no exceptions.

---

# 🌐 API RESPONSE FORMAT

```json
{ "status": "SUCCESS", "message": "...", "data": { ... } }
```
```json
{ "status": "ERROR", "message": "...", "data": null }
```
```json
{
  "status": "SUCCESS", "message": "OK",
  "data": { "items": [...], "page": 1, "size": 20, "totalElements": 100, "totalPages": 5 }
}
```

---

# 🔐 AUTH FLOWS

```
── Username/Password ────────────────────────────────────────────────────
POST /api/auth/login  { email, password }
  → BCrypt verify → issue accessToken (15min) + refreshToken (7d)

── Refresh Token ────────────────────────────────────────────────────────
POST /api/auth/refresh  { refreshToken }
  → verify signature + not blacklisted → issue new accessToken

── OAuth2 Google ────────────────────────────────────────────────────────
POST /api/auth/oauth2/google  { idToken }
  → Google TokenVerifier.verify() → upsert user (provider=GOOGLE) → issue JWT

── Phone OTP ────────────────────────────────────────────────────────────
POST /api/auth/otp/send   { phone }  → Redis SET otp:{phone} {6digit} EX 300
POST /api/auth/otp/verify { phone, otp }  → compare → DEL key → issue JWT
```

---

# 📊 ROLE-BASED ACCESS

| Endpoint | Role |
|---|---|
| `GET /api/products`, `GET /api/blog`, `GET /api/categories` | Public |
| `POST /api/orders`, `GET /api/orders` (own) | `ROLE_USER` |
| `GET /api/users/me`, `PUT /api/users/me` | `ROLE_USER` |
| `/api/admin/**` | `ROLE_ADMIN` or `ROLE_SUPERADMIN` |

---

# 🔧 TECH STACK

## Core
| Technology | Version | Role |
|---|---|---|
| Java | 17+ | Language |
| Spring Boot | 3.3+ | Application framework |
| Spring Web MVC | — | REST API (`@RestController`) |
| Spring Validation | — | Bean Validation 3.0 |
| Spring Data JPA | — | Repositories, Pageable, Specifications |
| Hibernate | 6 | JPA implementation |
| HikariCP | — | JDBC connection pool |
| MapStruct | 1.5+ | DTO ↔ Entity (NO manual mapping) |
| Lombok | — | Boilerplate reduction |

## Security
| Technology | Role |
|---|---|
| Spring Security 6 | Filter chain, `@PreAuthorize` |
| jjwt 0.12+ | JWT access + refresh tokens |
| Spring Security OAuth2 Client | Google & Facebook social login |
| Custom Phone OTP | 6-digit OTP → Redis TTL 5 min |
| BCryptPasswordEncoder | Password hashing (cost=12) |

## Database
| Technology | Role |
|---|---|
| PostgreSQL 15+ | Primary database |
| Flyway | Schema migrations |
| Spring Data JPA Auditing | Auto-fill 4 audit columns via `AuditorAware` |
| QueryDSL | Type-safe complex queries |
| Testcontainers | Real PostgreSQL in Docker for integration tests |

## Caching · Storage · Payment · Messaging · DevOps
| Technology | Role |
|---|---|
| Redis + Spring Cache | Catalog cache, OTP store, rate limiting |
| Caffeine | L1 in-memory cache |
| MinIO | Self-hosted S3-compatible object storage |
| VNPay · MoMo · ZaloPay | Vietnamese payment gateways |
| Spring Mail + SpeedSMS | Email + SMS notifications |
| Spring Events | Lightweight in-JVM async (default) |
| Kafka | Event streaming — Phase 5 only |
| Docker + Compose | App + PostgreSQL + Redis + MinIO |
| GitHub Actions | CI/CD pipeline |
| Nginx | Reverse proxy + SSL termination |

---

# 📋 TASK PLAN

## Phase 1 — Core Foundation 🔄 (4 / 8 modules done)

### P1-1: Project Bootstrap ✅
- [x] Khởi tạo Spring Boot 3.3 project (Maven · Java 17) — `pom.xml` ✅
- [x] Thêm dependencies: Web, Security, JPA, Validation, Flyway, Redis, Lombok, MapStruct, springdoc-openapi ✅
- [x] Cấu hình `application.yml` (dev / prod profiles) ✅
- [x] `docker-compose.yml`: PostgreSQL + Redis + MinIO ✅
- [x] Flyway migration `V1__init.sql` (copy từ `../database/01_ddl.sql`) ✅
- [x] Flyway migration `V2__seed.sql` (copy từ `../database/02_dml.sql`) ✅
- [x] `BaseEntity` với 4 audit columns + `AuditorAware` placeholder ✅
- [x] Entity mapping — 10 entities ánh xạ toàn bộ schema: ✅
  - `AdminUser` → `admin_users`
  - `User` → `users`
  - `Category` → `categories`
  - `Product` + `ProductTag` → `products` + `product_tags`
  - `BlogCategory` + `BlogPost` → `blog_categories` + `blog_posts`
  - `Order` + `OrderShipping` + `OrderItem` → `orders` + `order_shipping` + `order_items`
  - 6 Enum types (`UserProvider`, `AccountStatus`, `AdminRole`, `ProductBadge`, `OrderStatus`, `PaymentMethod`)
  - 6 `AttributeConverter` với `autoApply = true` — Java UPPERCASE ↔ PostgreSQL lowercase ENUM
- [x] `ApiResponse<T>` + `PageResponse<T>` wrapper ✅
- [x] `GlobalExceptionHandler` + `ErrorCode` (20 codes) + `AppException` ✅
- [x] `SecurityConfig` (temp permitAll + CORS) + `OpenApiConfig` → Swagger UI tại `/swagger-ui.html` ✅

### P1-2: Auth Module ✅
- [x] `POST /api/auth/register` — đăng ký email + password ✅
- [x] `POST /api/auth/login` — trả `accessToken` + `refreshToken` ✅
- [x] `POST /api/admin/auth/login` — admin login (username + password) → ROLE_ADMIN/ROLE_SUPERADMIN ✅
- [x] `POST /api/auth/refresh` — đổi refresh token lấy access token mới + rotation ✅
- [x] `POST /api/auth/logout` — xoá refresh token khỏi Redis whitelist ✅
- [x] JWT filter: validate `Authorization: Bearer <token>` — `JwtAuthFilter` ✅
- [x] `SecurityConfig`: whitelist public endpoints, protect `/api/admin/**` + JSON 401/403 handlers ✅
- [x] `AuditorAware` thực: đọc UUID từ JWT SecurityContext thay placeholder ✅
- [x] Flyway V3: `ALTER TABLE users ADD COLUMN password_hash`, drop FK trên audit columns ✅

### P1-3: User Module ✅
- [x] `GET  /api/users/me` — thông tin user đang đăng nhập (ROLE_USER) ✅
- [x] `PUT  /api/users/me` — cập nhật thông tin cá nhân (partial update name/phone/avatar) ✅
- [x] `PUT  /api/users/me/password` — đổi mật khẩu (verify current password) ✅
- [x] `GET  /api/admin/users` — admin: danh sách users (paginated, search by name/email/phone) ✅
- [x] `GET  /api/admin/users/{id}` — admin: chi tiết user ✅
- [x] `PUT  /api/admin/users/{id}/status` — admin: toggle active/inactive ✅
- [x] `DELETE /api/admin/users/{id}` — admin: xoá user (orders preserved via ON DELETE SET NULL) ✅
- [x] `SecurityUtil.currentUserId()` helper — extracts authenticated UUID from SecurityContext ✅
- [x] `UserMapper` (MapStruct, `componentModel = "spring"`) + 4-step business flow trong service ✅
- [x] `@PreAuthorize` ở controller — role-based authorization tại method level ✅
- [x] `User.orderCount` đọc thật từ DB qua `@Formula("(SELECT COUNT(*) FROM orders WHERE user_id = id)")` thay vì cached column — luôn chính xác kể cả khi cache stale ✅

### P1-4: Category Module ✅
- [x] `GET  /api/categories` — danh sách categories (public, sorted `sort_order ASC, name_vi ASC`) ✅
- [x] `GET  /api/categories/{slug}` — chi tiết category theo slug (public) ✅
- [x] `POST /api/admin/categories` — tạo (ROLE_ADMIN/SUPERADMIN, validate slug regex `^[a-z0-9-]+$`, slug uniqueness) ✅
- [x] `PUT  /api/admin/categories/{id}` — partial update (slug immutable để giữ SEO link) ✅
- [x] `DELETE /api/admin/categories/{id}` — guard: từ chối nếu còn product reference (FK NO ACTION → trả `CATEGORY_HAS_PRODUCTS` 409 thay vì để DB throw) ✅
- [x] `CategoryService`/`Impl` 4-step flow · `CategoryMapper` (MapStruct, `componentModel="spring"`) · 3 DTOs (Response, CreateRequest với `@Pattern` slug, UpdateRequest có guard slug-immutable) ✅
- [x] `ErrorCode.CATEGORY_HAS_PRODUCTS` (409) — error code mới ✅
- [x] `SecurityConfig`: `GET /api/categories/**` đã permitAll, admin endpoints đã yêu cầu role — không phải sửa ✅

### P1-5: Product Module ❌
- [ ] `GET  /api/products` — filter: category, price, badge; paginated
- [ ] `GET  /api/products/{slug}` — chi tiết sản phẩm
- [ ] `GET  /api/products/search?q=` — PostgreSQL FTS
- [ ] `POST /api/admin/products` — tạo
- [ ] `PUT  /api/admin/products/{id}` — sửa
- [ ] `DELETE /api/admin/products/{id}` — xoá
- [ ] `POST /api/admin/products/{id}/tags` — thêm tag
- [ ] `DELETE /api/admin/products/{id}/tags/{tag}` — xoá tag

### P1-6: Order Module ❌
- [ ] `POST /api/orders` — đặt hàng (user hoặc guest)
- [ ] `GET  /api/orders` — đơn hàng của user đang đăng nhập
- [ ] `GET  /api/orders/{id}` — chi tiết đơn
- [ ] `GET  /api/admin/orders` — filter: status, date; paginated
- [ ] `PUT  /api/admin/orders/{id}/status` — cập nhật trạng thái
- [ ] `DELETE /api/admin/orders/{id}` — xoá đơn

### P1-7: Blog Module ❌
- [ ] `GET  /api/blog` — danh sách bài đã publish (paginated)
- [ ] `GET  /api/blog/{slug}` — chi tiết bài viết
- [ ] `GET  /api/blog/categories` — danh sách blog categories
- [ ] `POST /api/admin/blog` — tạo bài
- [ ] `PUT  /api/admin/blog/{id}` — sửa bài
- [ ] `PUT  /api/admin/blog/{id}/publish` — publish / unpublish
- [ ] `DELETE /api/admin/blog/{id}` — xoá bài

### P1-8: Dashboard Module ❌
- [ ] `GET /api/admin/dashboard/stats` — tổng orders, revenue, users, products
- [ ] `GET /api/admin/dashboard/recent-orders` — 5 đơn gần nhất
- [ ] `GET /api/admin/dashboard/orders-by-status` — phân bố trạng thái

---

## Phase 2 — Auth Expansion ❌

### P2-1: OAuth2 Social Login ❌
- [ ] `POST /api/auth/oauth2/google` — verify idToken → upsert user → JWT
- [ ] `POST /api/auth/oauth2/facebook` — fetch user info → upsert → JWT
- [ ] Account linking: cùng email đã tồn tại → merge provider

### P2-2: Phone OTP Auth ❌
- [ ] `POST /api/auth/otp/send` — OTP → Redis TTL 5 min → SMS
- [ ] `POST /api/auth/otp/verify` — compare → delete → JWT
- [ ] Rate limiting: tối đa 3 lần gửi / phone / 10 phút

### P2-3: Email Features ❌
- [ ] `POST /api/auth/forgot-password` — gửi link reset
- [ ] `POST /api/auth/reset-password` — validate token → đổi password
- [ ] Order confirmation email (Spring Events)
- [ ] Order status update email

### P2-4: Redis Caching ❌
- [ ] Cache products (TTL 5 min) + `@CacheEvict` on admin write
- [ ] Cache categories (TTL 1h)
- [ ] Cache blog posts (TTL 5 min)
- [ ] Rate limiter cho OTP endpoints

---

## Phase 3 — Commerce ❌

### P3-1: File Upload (MinIO) ❌
- [ ] `POST /api/admin/upload/image` — upload ảnh → trả URL
- [ ] `POST /api/admin/upload/video` — upload video → trả URL
- [ ] `DELETE /api/admin/upload` — xoá file
- [ ] Validate MIME type + size (images ≤ 5MB, videos ≤ 100MB)

### P3-2: Payment Integration ❌
- [ ] VNPay: create URL + IPN callback
- [ ] MoMo: create deep link + notify callback
- [ ] ZaloPay: create order + callback
- [ ] Payment state machine: `pending → paid → failed → refunded`

---

## Phase 4 — Observability & Real-time ❌

### P4-1: Monitoring ❌
- [ ] Actuator: `/health`, `/metrics`, `/info`
- [ ] Prometheus scrape config
- [ ] Grafana dashboard
- [ ] Structured JSON logging (Logback)

### P4-2: Real-time Admin ❌
- [ ] WebSocket `/ws` với STOMP
- [ ] Topic `/topic/orders` — broadcast khi có đơn mới
- [ ] Topic `/topic/order-status` — broadcast khi admin thay status

---

## Phase 5 — Scale (Deferred) ❌

> Chỉ bắt đầu khi traffic/catalog thực sự cần.

### P5-1: Elasticsearch ❌
- [ ] Sync product catalog → Elasticsearch
- [ ] Thay PostgreSQL FTS bằng Elasticsearch query

### P5-2: Kafka ❌
- [ ] `OrderPlacedEvent`, `OrderStatusChangedEvent`, `ProductUpdatedEvent`

### P5-3: Microservices (If Warranted) ❌
- [ ] Tách services + Spring Cloud Gateway

---

# 🔧 DEV COMMANDS

```bash
# Start infra
docker compose up -d postgres redis minio

# Run (dev profile)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Run tests
./mvnw test

# Package (skip tests)
./mvnw package -DskipTests

# API docs
open http://localhost:8080/swagger-ui.html
```

---

# 📋 CHANGE LOG

| Date | Change | Files |
|---|---|---|
| 2026-04-26 | Initial CLAUDE.md — project context, tech stack, coding rules, full task plan | CLAUDE.md |
| 2026-04-26 | **P1-1 Entity Mapping** — khởi tạo project: `pom.xml`, `docker-compose.yml`, `application*.yml`, Flyway V1+V2; `BaseEntity` + `JpaConfig`; 6 enums + 6 converters; 10 entity classes ánh xạ toàn bộ 10 bảng PostgreSQL | 30 files mới |
| 2026-04-27 | **P1-1 hoàn chỉnh** — `ApiResponse<T>`, `PageResponse<T>`, `ErrorCode` (20 codes), `AppException`, `GlobalExceptionHandler` (5 exception types), `SecurityConfig` (permitAll + CORS), `OpenApiConfig` (Swagger UI + JWT scheme); cập nhật port 8081, thêm springdoc config | 7 files mới · application.yml |
| 2026-04-27 | **P1-2 Auth Module** — JWT HS256 access token (15 min) + opaque refresh token whitelist (Redis, 7 days, rotation); `JwtUtil`, `JwtAuthFilter`, `AuthController`, `AuthService`/`Impl`; `UserRepository`, `AdminUserRepository`; 5 auth DTOs; `SecurityConfig` → proper rule chain + JSON 401/403; `JpaConfig` → real `AuditorAware` from JWT; Flyway V3 (`password_hash` column + FK drop on `users` audit cols); `application.yml` + `application-prod.yml` JWT config | 13 files mới · 5 files cập nhật |
| 2026-04-27 | **UI Integration — Auth** — `AuthResponse` thêm `email` field; `AuthServiceImpl` truyền email cho user login/register; mapping `AuthController` endpoints với `AuthContext` (storefront) và `AdminAuthContext` (admin); `apiClient.ts` tạo cho cả 2 FE: fetch wrapper + token management (access in memory, refresh in localStorage) + auto-refresh on 401 | `AuthResponse.java` · `AuthServiceImpl.java` |
| 2026-04-28 | **P1-3 User Module** — 7 endpoints (3 self-service + 4 admin); `UserController` (`/api/users/me/**`) + `AdminUserController` (`/api/admin/users/**`); `UserService`/`Impl` 4-step flow; `UserMapper` (MapStruct); 4 DTOs (`UserResponse`, `UpdateUserRequest`, `ChangePasswordRequest`, `UpdateUserStatusRequest`); `UserRepository.search()` paginated query (name/email/phone, case-insensitive); `SecurityUtil.currentUserId()` helper; `@PreAuthorize` cho role-based authorization | 11 files mới · UserRepository cập nhật |
| 2026-05-10 | **P1-4 Category Module** — 5 endpoints theo plan: `GET /api/categories` (public, sort sort_order+name_vi), `GET /api/categories/{slug}` (public, by slug), `POST /api/admin/categories` (admin, slug regex `^[a-z0-9-]+$` + slug uniqueness), `PUT /api/admin/categories/{id}` (admin, partial — slug intentionally immutable để giữ SEO link, có `@Pattern("^$")` guard ở DTO để client không lén đổi), `DELETE /api/admin/categories/{id}` (admin, guard via `EntityManager` count Product → trả `CATEGORY_HAS_PRODUCTS` 409 thay vì để FK NO ACTION làm PG raise error khó hiểu). `CategoryService`/`Impl` 4-step flow; `CategoryMapper` (MapStruct `componentModel="spring"`); 3 DTOs với Bean Validation; `CategoryRepository` extends JpaRepository (findBySlug, existsBySlug, findAllByOrderBySortOrderAscNameViAsc). Thêm `ErrorCode.CATEGORY_HAS_PRODUCTS` (409). SecurityConfig đã có sẵn rule cho `/api/categories/**` public + `/api/admin/**` role-protected — không phải sửa. `mvn compile` pass. | 9 files mới (`module/category/{controller×2,service×2,mapper,repository,dto×3}`) · `ErrorCode.java` cập nhật |
| 2026-05-10 | **P1-3 fix — Real DB data** — 2 sửa quan trọng đảm bảo module thật sự đọc dữ liệu từ DB: (1) `UserMapper` thêm `componentModel = "spring"` — trước đây `@Mapper` không có config này nên MapStruct chỉ sinh `INSTANCE` static, Spring DI sẽ throw `NoSuchBeanDefinitionException` khi `UserServiceImpl` inject `UserMapper`. (2) `User.orderCount` đổi từ stored column `@Column(name="order_count")` (cached, không tự update khi tạo order mới) sang `@Formula("(SELECT COUNT(*) FROM orders o WHERE o.user_id = id)")` — Hibernate compute on-the-fly, luôn phản ánh count thật. Verify `mvn compile` pass + `UserMapperImpl` được sinh với `@Component`. | `module/user/mapper/UserMapper.java` · `module/user/entity/User.java` |

---

**These guidelines are working if:** business logic stays in Service, Controllers stay thin, every write goes through the 4-step flow, and entity changes trace back to schema changes in `db/migration/`.
