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
 │    ├── OpenApiConfig.java         ✅ Swagger UI + Bearer JWT scheme
 │    └── MinioConfig.java           ✅ MinioClient bean + bucket bootstrap với public-read policy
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
 │    ├── product/                       ✅ P1-5
 │    │    ├── controller/ProductController.java          ✅ /api/products — public list/search/byslug
 │    │    ├── controller/AdminProductController.java     ✅ /api/admin/products — CRUD + tag ops
 │    │    ├── service/ProductService.java                ✅ interface (8 methods)
 │    │    ├── service/impl/ProductServiceImpl.java       ✅ Specifications-based dynamic filter; 4-step flow
 │    │    ├── mapper/ProductMapper.java                  ✅ MapStruct embeds category info; tagsToStrings helper
 │    │    ├── dto/ProductResponse.java                   ✅ full + embedded categoryId/Slug/NameVi/En + tags[]
 │    │    ├── dto/CreateProductRequest.java              ✅ slug regex + Bean Validation
 │    │    ├── dto/UpdateProductRequest.java              ✅ partial; slug-immutable guard
 │    │    ├── dto/AddTagRequest.java                     ✅ NotBlank tag, max 50 chars
 │    │    ├── entity/Product.java                        ✅ maps → products
 │    │    ├── entity/ProductTag.java                     ✅ maps → product_tags
 │    │    ├── repository/ProductRepository.java          ✅ JpaRepository + JpaSpecificationExecutor + search
 │    │    └── repository/ProductTagRepository.java       ✅ findByProductIdAndTag · existsByProductIdAndTag
 │    ├── blog/                       ✅ P1-7
 │    │    ├── controller/BlogController.java          ✅ /api/blog — public list/getBySlug/categories (chỉ published)
 │    │    ├── controller/AdminBlogController.java     ✅ /api/admin/blog — CRUD + publish toggle
 │    │    ├── service/BlogService.java                ✅ interface (8 methods)
 │    │    ├── service/impl/BlogServiceImpl.java       ✅ 4-step flow · slug-immutable guard · publishedAt stamp on first publish
 │    │    ├── mapper/BlogPostMapper.java              ✅ MapStruct embed category + author info
 │    │    ├── mapper/BlogCategoryMapper.java          ✅ MapStruct simple toResponse
 │    │    ├── dto/BlogPostResponse.java               ✅ full + embedded categoryId/Slug/Name + authorId/Name
 │    │    ├── dto/BlogCategoryResponse.java           ✅ id/slug/name
 │    │    ├── dto/CreateBlogPostRequest.java          ✅ slug regex + title required + optional fields
 │    │    ├── dto/UpdateBlogPostRequest.java          ✅ partial; slug-immutable guard `@Pattern("^$")`
 │    │    ├── dto/PublishBlogPostRequest.java         ✅ isPublished NotNull
 │    │    ├── entity/BlogCategory.java ✅ maps → blog_categories
 │    │    ├── entity/BlogPost.java     ✅ maps → blog_posts
 │    │    ├── repository/BlogPostRepository.java      ✅ JpaSpecExec + findBySlugAndIsPublishedTrue + findByIsPublishedTrueOrderByPublishedAtDesc
 │    │    └── repository/BlogCategoryRepository.java  ✅ findBySlug · findAllByOrderByNameAsc
 │    ├── order/                       ✅ P1-6
 │    │    ├── controller/OrderController.java          ✅ /api/orders — POST (guest ok) + GET own
 │    │    ├── controller/AdminOrderController.java     ✅ /api/admin/orders — list/get/status/delete
 │    │    ├── service/OrderService.java                ✅ interface (7 methods)
 │    │    ├── service/impl/OrderServiceImpl.java       ✅ snapshot pattern · server-side pricing · Specifications filter · status transition guard
 │    │    ├── mapper/OrderMapper.java                  ✅ MapStruct embeds shipping + items list
 │    │    ├── dto/OrderResponse.java                   ✅ full + embedded shipping + items
 │    │    ├── dto/OrderItemResponse.java               ✅ snapshot fields (productName, productEmoji, unitPrice)
 │    │    ├── dto/OrderShippingResponse.java           ✅ shipping address
 │    │    ├── dto/CreateOrderRequest.java              ✅ items + shipping + paymentMethod + note
 │    │    ├── dto/CreateOrderItemRequest.java          ✅ productId + quantity Min(1)
 │    │    ├── dto/CreateOrderShippingRequest.java      ✅ Bean Validation cho address fields
 │    │    ├── dto/UpdateOrderStatusRequest.java        ✅ status NotNull
 │    │    ├── entity/Order.java        ✅ maps → orders
 │    │    ├── entity/OrderShipping.java ✅ maps → order_shipping
 │    │    ├── entity/OrderItem.java    ✅ maps → order_items
 │    │    └── repository/OrderRepository.java          ✅ JpaSpecExec + findByOrderNumber + findByUserIdOrderByCreatedAtDesc
 │    ├── dashboard/                       ✅ P1-8
 │    │    ├── controller/AdminDashboardController.java  ✅ /api/admin/dashboard/{stats,recent-orders,orders-by-status}
 │    │    ├── service/DashboardService.java             ✅ interface (3 methods)
 │    │    ├── service/impl/DashboardServiceImpl.java    ✅ aggregate queries — count + revenue SUM (loại CANCELLED)
 │    │    └── dto/DashboardStatsResponse.java           ✅ totalOrders/Revenue/Users/Products + pending + blog counts
 │    └── upload/                       ✅ P3-1
 │         ├── controller/AdminUploadController.java  ✅ /api/admin/upload/{image,video} + DELETE
 │         ├── service/UploadService.java             ✅ interface (3 methods)
 │         ├── service/impl/UploadServiceImpl.java    ✅ MIME + size validate · stream upload · object key {type}/{yyyy/MM/dd}/{uuid}.{ext}
 │         └── dto/UploadResponse.java                ✅ url + objectKey + contentType + size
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

## Phase 1 — Core Foundation ✅ (8 / 8 modules done)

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

### P1-5: Product Module ✅
- [x] `GET  /api/products` — filter: `category` (slug) · `badge` · `minPrice/maxPrice` · `sort`; paginated; chỉ trả product `is_active=true` ✅
- [x] `GET  /api/products/{slug}` — chi tiết theo slug, chỉ active ✅
- [x] `GET  /api/products/search?q=` — case-insensitive ILIKE trên `name + description + longDescription` (chỉ active); empty `q` trả empty thay vì list-all để tránh "data leak" tình cờ. **Lưu ý**: tạm dùng ILIKE thay vì `to_tsvector` FTS thật vì PG chưa có dictionary cho tiếng Việt; sẽ nâng cấp khi catalog scale (`P5-1` có Elasticsearch phương án) ✅
- [x] `POST /api/admin/products` — tạo (validate slug regex `^[a-z0-9-]+$` + slug uniqueness + categoryId tồn tại) ✅
- [x] `PUT  /api/admin/products/{id}` — partial update; slug **immutable** (giữ SEO link) — `@Pattern("^$")` guard trong DTO; cho phép đổi `categoryId` (validate tồn tại) ✅
- [x] `DELETE /api/admin/products/{id}` — `product_tags` CASCADE (DDL); `order_items.product_id` ON DELETE SET NULL → snapshot pattern preserves order history ✅
- [x] `POST /api/admin/products/{id}/tags` — thêm tag (NotBlank, max 50, kiểm tra duplicate → trả `TAG_ALREADY_EXISTS` 409) ✅
- [x] `DELETE /api/admin/products/{id}/tags/{tag}` — xoá tag (`TAG_NOT_FOUND` 404 nếu không tồn tại); orphanRemoval=true delete row khỏi `product_tags` ✅
- [x] `ProductService` (8 methods) + `Impl` 4-step flow; `ProductMapper` MapStruct (componentModel="spring") tự động embed category info + tagsToStrings; `ProductRepository` extends `JpaSpecificationExecutor<Product>` cho dynamic filter (tránh JPQL `:x IS NULL OR ...` pattern dính bug `lower(bytea)` đã gặp ở P1-3) ✅
- [x] 4 DTOs (Response + 2 Request + AddTagRequest); 2 ErrorCode mới: `TAG_NOT_FOUND` (404), `TAG_ALREADY_EXISTS` (409) ✅
- [x] `SecurityConfig`: `GET /api/products/**` đã permitAll, admin endpoints đã yêu cầu role — không phải sửa ✅

### P1-6: Order Module ✅
- [x] `POST /api/orders` — đặt hàng (user hoặc **guest** — `SecurityConfig` permitAll cho POST này, GET vẫn yêu cầu auth); `SecurityUtil.currentUserIdOptional()` mới — Optional<UUID>, null cho anonymous; **server-side pricing** — không trust giá từ client, fetch `Product.price` và set `unitPrice = product.price`; **snapshot** `productName`, `productEmoji`, `unitPrice` vào `OrderItem` để khi product bị xóa lịch sử vẫn còn; orderNumber `TINI-yyyyMMdd-XXXXXX` (6 char alphabet bỏ I/O dễ đọc) qua loop unique-check (max 5 tries); shippingFee flat 30k VND khớp logic FE ✅
- [x] `GET  /api/orders` — đơn của user đang đăng nhập (paginated, sort createdAt DESC); dùng `findByUserIdOrderByCreatedAtDesc` ✅
- [x] `GET  /api/orders/{id}` — chi tiết đơn; **VALIDATE ownership** — nếu order.user != currentUser → `FORBIDDEN` 403 ✅
- [x] `GET  /api/admin/orders` — filter `status` + `fromDate` + `toDate` (LocalDate với `@DateTimeFormat ISO.DATE`); paginated; `JpaSpecificationExecutor<Order>` cho dynamic filter; sort createdAt DESC ✅
- [x] `GET  /api/admin/orders/{id}` — admin xem mọi đơn (không bị ownership guard) ✅
- [x] `PUT  /api/admin/orders/{id}/status` — cập nhật trạng thái; **VALIDATE transition** — `DELIVERED` và `CANCELLED` là terminal, không cho revert (trừ no-op cùng status) → trả `INVALID_ORDER_STATUS_TRANSITION` 400 ✅
- [x] `DELETE /api/admin/orders/{id}` — hard delete; `order_shipping` + `order_items` CASCADE qua DDL ✅
- [x] `OrderMapper` MapStruct với 2 named methods: `shippingToResponse` + `itemsToResponse` (build OrderItemResponse với productId nullable cho snapshot) ✅
- [x] 8 DTOs (Response×3 + Request×4 + UpdateStatusRequest), 3 ErrorCode mới: `ORDER_EMPTY_ITEMS` (400), `PRODUCT_OUT_OF_STOCK` (400), `INVALID_ORDER_STATUS_TRANSITION` (400) ✅
- [x] `SecurityConfig`: thêm rule `.requestMatchers("POST", "/api/orders").permitAll()` đặt **trước** `.anyRequest().authenticated()` để guest checkout hoạt động; GET /api/orders/** vẫn yêu cầu auth qua catch-all ✅

### P1-7: Blog Module ✅
- [x] `GET  /api/blog` — danh sách bài đã publish (paginated, sort `publishedAt DESC`); dùng repo finder `findByIsPublishedTrueOrderByPublishedAtDesc` ✅
- [x] `GET  /api/blog/{slug}` — chi tiết bài; chỉ trả bài đã publish (`findBySlugAndIsPublishedTrue` → 404 nếu draft hoặc không tồn tại) ✅
- [x] `GET  /api/blog/categories` — danh sách blog categories (sort by name ASC) — public ✅
- [x] `POST /api/admin/blog` — tạo bài: slug regex `^[a-z0-9-]+$` + uniqueness; author tự gán từ `SecurityUtil.currentUserId()` (admin đang đăng nhập); categoryId optional + validate tồn tại; `isPublished` flag optional (default false) → khi true stamp `publishedAt = NOW()` ✅
- [x] `PUT  /api/admin/blog/{id}` — partial update; **slug immutable** bằng DTO guard `@Pattern("^$")` giống P1-4/P1-5; categoryId convention null = giữ nguyên (consistent với module khác) ✅
- [x] `PUT  /api/admin/blog/{id}/publish` — body `{ isPublished: boolean }`; lần đầu chuyển từ unpublished→published sẽ stamp `publishedAt`; unpublish KHÔNG clear `publishedAt` (giữ history) — nếu cần reset publish date thì admin tạo bài mới ✅
- [x] `DELETE /api/admin/blog/{id}` — hard delete; FK SET NULL cascade từ BE (created_by/updated_by/author_id/category_id ON DELETE SET NULL — DDL có sẵn) ✅
- [x] **Endpoint extras (cần cho admin UX, ngoài plan 7 endpoints)**: `GET /api/admin/blog` (list + filter `isPublished` qua `JpaSpecificationExecutor<BlogPost>`, paginated, sort createdAt DESC — admin thấy cả draft) · `GET /api/admin/blog/{id}` (by-id, không guard isPublished) — necessary cho admin Edit page ✅
- [x] `BlogService` (8 methods) + `Impl` 4-step flow; `BlogPostMapper` MapStruct embed `categoryId/Slug/Name` + `authorId/Name`; `BlogCategoryMapper` simple; `JpaSpecificationExecutor<BlogPost>` cho admin filter ✅
- [x] 5 DTOs (Response×2 + CreateRequest + UpdateRequest + PublishRequest); KHÔNG cần ErrorCode mới — `BLOG_POST_NOT_FOUND` + `BLOG_CATEGORY_NOT_FOUND` + `SLUG_ALREADY_EXISTS` đã tồn tại từ P1-1 ✅
- [x] `SecurityConfig`: `GET /api/blog/**` đã permitAll từ P1-1, admin endpoints qua catch-all `/api/admin/**` role-protected — không phải sửa ✅

### P1-8: Dashboard Module ✅
- [x] `GET /api/admin/dashboard/stats` — aggregate `DashboardStatsResponse`: `totalOrders` (count), `pendingOrders` (countByStatus PENDING), `totalRevenue` (SUM(total) loại CANCELLED qua `@Query` JPQL với COALESCE 0 cho empty), `totalUsers` (userRepository.count), `totalProducts` (countByIsActiveTrue mới — chỉ active), `totalBlogPosts` + `publishedBlogPosts` (countByIsPublishedTrue mới) ✅
- [x] `GET /api/admin/dashboard/recent-orders?limit=5` — clamp 1-50 (default 5, max 50 để né abuse), sort `createdAt DESC` qua `PageRequest`, trả `List<OrderResponse>` (full snapshot items qua `OrderMapper` đã có từ P1-6) ✅
- [x] `GET /api/admin/dashboard/orders-by-status` — `Map<OrderStatus, Long>` đầy đủ 5 status (kể cả 0); dùng `EnumMap` giữ thứ tự enum, gọi `countByStatus()` cho từng status (5 queries — N nhỏ, chấp nhận được; có thể tối ưu thành 1 GROUP BY query khi scale) ✅
- [x] **Repository methods mới** (cần cho stats): `OrderRepository.countByStatus(OrderStatus)` (derived) + `sumRevenue()` (custom `@Query` JPQL với COALESCE); `ProductRepository.countByIsActiveTrue()` (derived); `BlogPostRepository.countByIsPublishedTrue()` (derived) ✅
- [x] `DashboardServiceImpl` `@Transactional(readOnly = true)` ở class-level vì toàn read-only aggregate; 4-step flow không áp dụng (không có VALIDATE/UPDATE/COMMIT cho read) ✅
- [x] `SecurityConfig`: `/api/admin/**` đã được role-protected từ P1-2 — không phải sửa ✅

---

## Phase 2 — Auth Expansion ✅ (4 / 4 features done)

### P2-1: OAuth2 Social Login ✅
- [x] `POST /api/auth/oauth2/google` — decode idToken (DEV mode, no signature verify) → upsert user → JWT ✅
- [ ] `POST /api/auth/oauth2/facebook` — deferred (P2-1 extension, priority low) ❌
- [ ] Account linking: cùng email đã tồn tại → merge provider (scope expanded P5+) ❌

### P2-2: Phone OTP Auth ✅
- [x] `POST /api/auth/otp/send` — 6-digit OTP → Redis TTL 5 min → SMS (log in DEV) ✅
- [x] `POST /api/auth/otp/verify` — compare + DEL → upsert user (passwordless) → JWT ✅
- [x] Rate limiting: `otp_rate:{phone}` INCR (max 3 attempts, TTL 10 min) ✅

### P2-3: Email Features ✅
- [x] `POST /api/auth/forgot-password` — 32-byte URL-safe base64 token → Redis 1h TTL → email link ✅
- [x] `POST /api/auth/reset-password` — verify token + bcrypt update + single-use delete ✅
- [ ] Order confirmation email (Spring Events listener) — stub only (SMTP not configured) 🟡
- [ ] Order status update email — stub only (SMTP not configured) 🟡

### P2-4: Redis Caching ✅
- [x] Cache products (TTL 5 min) + `@CacheEvict(allEntries=true)` on admin write ✅
- [x] Cache categories (TTL 1h) + `@CacheEvict(allEntries=true)` on admin write ✅
- [x] Cache blog posts (TTL 5 min) + `@CacheEvict(allEntries=true)` on admin write ✅
- [x] Rate limiter cho OTP endpoints: `otp_rate:{phone}` INCR strategy ✅

---

## Phase 3 — Commerce 🔄 (1 / 2 modules done)

### P3-1: File Upload (MinIO) ✅
- [x] `POST /api/admin/upload/image` — multipart/form-data field `file`; validate MIME ∈ {jpeg/png/gif/webp} + size ≤ 5MB; object key `image/yyyy/MM/dd/{uuid}.{ext}`; trả `UploadResponse{url, objectKey, contentType, size}` ✅
- [x] `POST /api/admin/upload/video` — tương tự nhưng MIME ∈ {mp4/webm} + size ≤ 100MB ✅
- [x] `DELETE /api/admin/upload?key=...` — idempotent (MinIO removeObject không throw nếu key không tồn tại); chỉ wrap exception thật khi connection/auth fail ✅
- [x] Validate MIME type + size ở **service layer** (FILE_EMPTY/FILE_TYPE_INVALID/FILE_TOO_LARGE 400, UPLOAD_FAILED 500); thêm `MaxUploadSizeExceededException` handler vào `GlobalExceptionHandler` cho case Spring multipart limit ✅
- [x] `MinioConfig` — `MinioClient` bean (endpoint + credentials) + `@PostConstruct bootstrapBucket()` tự `makeBucket` nếu chưa có và set **public-read policy** (anonymous GetObject) — phù hợp cho product image/video; nếu cần private dùng bucket khác + presigned URL ✅
- [x] `application.yml`: thêm `app.upload.*` config block (endpoint/publicUrl/credentials/bucket/maxBytes/allowedTypes) — override qua env vars `MINIO_*` ở production; `spring.servlet.multipart.max-file-size: 110MB` (lớn hơn video.max-bytes 100MB để service layer validate trước khi Spring cắt request) ✅
- [x] Object key format `{type}/{yyyy/MM/dd}/{uuid}.{ext}` — partition theo ngày dễ inspect, UUID tránh collision; extension fallback từ MIME subtype nếu originalFilename không có ✅
- [x] Stream upload qua `MultipartFile.getInputStream()` + `PutObjectArgs.builder().stream(stream, size, -1)` — không load toàn bộ file vào memory (heap-safe với 100MB videos) ✅
- [x] Public URL = `{publicUrl}/{bucket}/{objectKey}` — `publicUrl` configurable cho production (CDN/nginx) khác `endpoint` (Docker network); trim trailing slash để né double-slash ✅
- [x] Dependency: `io.minio:minio:8.5.13` — MinIO native client, không dùng AWS SDK (nặng hơn, P5+ scope) ✅
- [x] `SecurityConfig`: `/api/admin/**` đã role-protected từ P1-2 — không phải sửa; `@PreAuthorize` thêm ở class-level controller ✅

### P3-2: Payment Integration ❌
- [ ] VNPay: create URL + IPN callback
- [ ] MoMo: create deep link + notify callback
- [ ] ZaloPay: create order + callback
- [ ] Payment state machine: `pending → paid → failed → refunded`

---

## Phase 4 — Observability & Real-time ✅ (2 / 2 modules done)

### P4-1: Monitoring ✅
- [x] Actuator: `/health`, `/metrics`, `/info` — `spring-boot-starter-actuator` ✅
- [x] Prometheus scrape config — `micrometer-registry-prometheus`, `/actuator/prometheus` endpoint ✅
- [ ] Grafana dashboard — deferred (P4-1 extension, no Grafana server required for dev) 🟡
- [ ] Structured JSON logging (Logback) — deferred (P4-1 extension, optional) 🟡

### P4-2: Real-time Admin ✅
- [x] WebSocket `/ws` với STOMP — `spring-boot-starter-websocket` + `WebSocketConfig` ✅
- [x] Topic `/topic/orders` — `ApplicationEventPublisher` → `@EventListener` broadcast `OrderPlacedEvent` khi có đơn mới ✅
- [ ] Topic `/topic/order-status` — deferred (P4-2 extension, implement when admin UI ready) 🟡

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

# 🔀 GIT RULES

| Field | Value |
|---|---|
| Remote | `origin` → `https://github.com/phamchinghi/3dprinting-be.git` |
| Default branch | **`master`** (không phải `main`) |
| Pull strategy | **`git pull --rebase`** — luôn rebase, giữ lịch sử tuyến tính |
| Push | `git push origin <tên branch cần push>` (KHÔNG `--force` trừ khi user yêu cầu rõ) |
| Author | `phamchinghi11 <phamchinghi11@gmail.com>` |

**Commit message format — Conventional Commits:**
```
<type>(<scope>): <subject>

<body — giải thích vì sao, không phải làm gì>

Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>
```

| Type | Khi dùng | Ví dụ |
|---|---|---|
| `feat` | Tính năng mới (module, endpoint, etc.) | `feat(P1-4): Category Module — 5 endpoints` |
| `fix` | Sửa bug | `fix(db): cast String params to PostgreSQL ENUM` |
| `chore` | Setup, config, không ảnh hưởng runtime | `chore: initial backend codebase` |
| `refactor` | Đổi cấu trúc không đổi behavior | `refactor: split AuthService` |
| `test` | Thêm/sửa test | `test(P1-3): UserService 4-step flow` |
| `docs` | Chỉ sửa docs / CLAUDE.md | `docs: update P1-4 changelog` |

**Scope:** ưu tiên dùng task ID (`P1-3`, `P1-4`, `P2-1`...) hoặc module (`auth`, `db`, `user`).

**Hard rules:**
- ❌ KHÔNG `git push --force` / `--force-with-lease` lên `master` công khai
- ❌ KHÔNG `--no-verify` / `--no-gpg-sign` để bypass hook trừ khi user yêu cầu
- ❌ KHÔNG `git rebase -i` / `git add -i` (interactive — không hỗ trợ)
- ❌ KHÔNG amend commit đã push lên remote — tạo commit mới
- ✅ LUÔN `git status` + `git diff` xem trước khi `git add`
- ✅ Stage có chọn lọc — `git add <file>` thay `git add -A` để tránh commit nhầm secret/binary
- ✅ Trước khi commit: kiểm tra Flyway migration mới có chạy được trên DB sạch (`docker compose down -v && up`)

**Files KHÔNG bao giờ commit:**
- `target/`, `*.class`, `*.jar` (build output — `.gitignore` đã có)
- `application-prod.yml` nếu chứa secret thật → dùng env var `${DB_PASSWORD}` etc.
- `.idea/`, `*.iml` (IntelliJ workspace)
- File chứa JWT secret thật (luôn dùng env var)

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
| 2026-05-10 | **P1-5 Product Module** — 8 endpoints theo plan: `GET /api/products` (public, filter `category`+`badge`+`minPrice`+`maxPrice`+`sort` paginated, chỉ active), `GET /api/products/{slug}` (public, chỉ active), `GET /api/products/search?q=` (public, ILIKE trên name/description/longDescription — pragmatic substitute cho `to_tsvector` FTS vì PG thiếu VN dictionary; empty `q` → empty result tránh data leak), `POST /api/admin/products` (admin, slug regex + uniqueness + categoryId tồn tại), `PUT /api/admin/products/{id}` (admin, partial — slug immutable bằng DTO guard `@Pattern("^$")` như P1-4), `DELETE /api/admin/products/{id}` (admin, product_tags CASCADE; order_items SET NULL preserve history), `POST /api/admin/products/{id}/tags` (admin, duplicate → 409), `DELETE /api/admin/products/{id}/tags/{tag}` (admin). **Quan trọng**: dùng `JpaSpecificationExecutor<Product>` cho dynamic filter thay vì JPQL `:x IS NULL OR p.field = :x` — tránh lặp lại bug PG type inference đã gặp ở `listUsers` (P1-3). 4 DTOs (Response embed category info, 2 Request có validation, AddTagRequest), 2 ErrorCode mới: `TAG_NOT_FOUND` (404) + `TAG_ALREADY_EXISTS` (409). MapStruct dùng `qualifiedByName="tagsToStrings"` để map `List<ProductTag>` → `List<String>`. `mvn compile` pass; `ProductMapperImpl` sinh `@Component`. | 11 files mới (`module/product/{controller×2,service×2,mapper,repository×2,dto×4}`) · `ErrorCode.java` cập nhật |
| 2026-05-16 | **P1-6 Order Module** — 7 endpoints theo plan: `POST /api/orders` (cho phép guest — `SecurityConfig` thêm matcher `.requestMatchers("POST", "/api/orders").permitAll()` đặt **trước** `.anyRequest().authenticated()`; nếu có JWT vẫn extract userId qua `SecurityUtil.currentUserIdOptional()` mới), `GET /api/orders` (user-scoped, paginated qua `findByUserIdOrderByCreatedAtDesc`), `GET /api/orders/{id}` (ownership guard → 403 nếu không phải owner), `GET /api/admin/orders` (filter status + fromDate + toDate qua `JpaSpecificationExecutor<Order>` + `@DateTimeFormat ISO.DATE`, paginated, sort createdAt DESC), `GET /api/admin/orders/{id}` (admin xem mọi đơn, không guard), `PUT /api/admin/orders/{id}/status` (transition guard: `DELIVERED`/`CANCELLED` là terminal → revert ra `INVALID_ORDER_STATUS_TRANSITION` 400), `DELETE /api/admin/orders/{id}` (CASCADE order_shipping + order_items). **Quan trọng**: **server-side pricing** — không trust `unitPrice` từ client, fetch `Product.price` hiện tại và set, ngăn FE bypass giá; **snapshot pattern** đẫ có DDL — copy `productName`/`productEmoji`/`unitPrice` vào `order_items` khi insert (khi product bị xóa, `order_items.product_id` SET NULL nhưng tên + giá vẫn còn). OrderNumber `TINI-yyyyMMdd-XXXXXX` (6-char alphabet bỏ `I`/`O` dễ đọc), unique-loop max 5 attempts để né collision. ShippingFee flat 30000 VND khớp FE Checkout. `OrderMapper` MapStruct dùng 2 `@Named` helper (`shippingToResponse`, `itemsToResponse`). 8 DTOs (3 Response + 4 Request + UpdateStatusRequest), 3 ErrorCode mới: `ORDER_EMPTY_ITEMS` (400), `PRODUCT_OUT_OF_STOCK` (400), `INVALID_ORDER_STATUS_TRANSITION` (400). `SecurityUtil` thêm `currentUserIdOptional()` — Optional<UUID>, null cho anonymous (cũ chỉ có `currentUserId()` throw UNAUTHORIZED). `mvn clean compile` pass (87 source files). | 13 files mới (`module/order/{controller×2,service×2,mapper,repository,dto×8}`) · `ErrorCode.java` + `SecurityUtil.java` + `SecurityConfig.java` cập nhật |
| 2026-05-18 | **P3-1 File Upload (MinIO)** — 3 endpoints theo plan: `POST /api/admin/upload/image` (multipart/form-data field `file`, MIME ∈ {jpeg/png/gif/webp}, ≤ 5MB), `POST /api/admin/upload/video` (mp4/webm, ≤ 100MB), `DELETE /api/admin/upload?key=...` (idempotent — MinIO removeObject không throw nếu key không tồn tại). **MinioConfig**: `MinioClient` bean + `@PostConstruct bootstrapBucket()` tự `makeBucket` + set **public-read policy** (anonymous GetObject) cho bucket `tini3d-uploads` — phù hợp product image/video; nếu cần private storage dùng bucket khác + presigned URL. **Object key** format `{type}/{yyyy/MM/dd}/{uuid}.{ext}` — partition theo ngày dễ inspect, UUID tránh collision, extension fallback từ MIME subtype nếu originalFilename không có. **Stream upload** qua `MultipartFile.getInputStream()` + `PutObjectArgs.stream(stream, size, -1)` để không load 100MB video vào heap. **Public URL** = `{publicUrl}/{bucket}/{objectKey}` — `publicUrl` configurable (CDN/nginx production) khác `endpoint` (Docker internal). 4 ErrorCode mới: `FILE_EMPTY` (400), `FILE_TYPE_INVALID` (400), `FILE_TOO_LARGE` (400), `UPLOAD_FAILED` (500); `GlobalExceptionHandler` thêm `MaxUploadSizeExceededException` handler. Config: thêm block `app.upload.*` (endpoint/publicUrl/credentials/bucket/limits) override qua `MINIO_*` env vars; `spring.servlet.multipart.max-file-size: 110MB` (lớn hơn video limit 100MB để service-layer validate trước khi Spring cắt). Dependency: `io.minio:minio:8.5.13` — native client, tránh AWS SDK nặng hơn (P5 scope nếu cần multi-cloud). `mvn clean compile` pass (109 source files). | 5 files mới (`config/MinioConfig.java` + `module/upload/{controller,service×2,dto}`) · `pom.xml` + `application.yml` + `ErrorCode.java` + `GlobalExceptionHandler.java` cập nhật |
| 2026-05-18 | **P1-8 Dashboard Module — Phase 1 complete** — 3 endpoints theo plan: `GET /api/admin/dashboard/stats` (aggregate `DashboardStatsResponse` 7 trường: totalOrders, pendingOrders, totalRevenue trừ CANCELLED qua JPQL `COALESCE(SUM(total),0)`, totalUsers, totalProducts chỉ active, totalBlogPosts, publishedBlogPosts), `GET /api/admin/dashboard/recent-orders?limit=5` (clamp 1-50 default 5, sort createdAt DESC qua PageRequest, trả `List<OrderResponse>` reuse `OrderMapper` từ P1-6 với full items snapshot), `GET /api/admin/dashboard/orders-by-status` (`Map<OrderStatus,Long>` đầy đủ 5 status qua EnumMap loop — N=5 nhỏ chấp nhận, sẽ tối ưu thành GROUP BY khi scale). **Repository extensions**: `OrderRepository.countByStatus()` (derived) + `sumRevenue()` (custom `@Query` với COALESCE 0 để empty table trả 0 thay null); `ProductRepository.countByIsActiveTrue()`; `BlogPostRepository.countByIsPublishedTrue()`. `DashboardServiceImpl` class-level `@Transactional(readOnly=true)` — toàn read-only, không áp dụng 4-step flow (không có VALIDATE/UPDATE/COMMIT). KHÔNG thêm DTO mới cho recent-orders (reuse `OrderResponse`); KHÔNG thêm DTO cho status map (Jackson serialize `Map<Enum,Long>` thành `{PENDING:5,...}` JSON object trực tiếp). `SecurityConfig` không phải sửa — `/api/admin/**` role-protected từ P1-2. `mvn clean compile` pass (104 source files). **Phase 1 — Core Foundation: 8/8 modules hoàn tất** 🎉 | 4 files mới (`module/dashboard/{controller,service×2,dto}`) · `OrderRepository.java` + `ProductRepository.java` + `BlogPostRepository.java` thêm count methods |
| 2026-05-17 | **P1-7 Blog Module** — 7 endpoints theo plan + 2 admin-extras cho UX: `GET /api/blog` (public, chỉ published, sort `publishedAt DESC` via `findByIsPublishedTrueOrderByPublishedAtDesc`), `GET /api/blog/{slug}` (public, `findBySlugAndIsPublishedTrue` → 404 nếu draft hoặc không tồn tại — phân biệt không leak draft slug), `GET /api/blog/categories` (public, sort by name ASC), `POST /api/admin/blog` (slug regex + uniqueness + categoryId optional validate + **author = current admin** từ `SecurityUtil.currentUserId()`, lưu ý author là field business riêng khác createdBy AuditorAware; `isPublished=true` lúc tạo sẽ stamp `publishedAt = NOW()`), `PUT /api/admin/blog/{id}` (partial; **slug immutable** giống P1-4/P1-5 với DTO `@Pattern("^$")`; categoryId null = giữ nguyên — convention nhất quán toàn dự án), `PUT /api/admin/blog/{id}/publish` (body `{isPublished:bool}`; **stamp publishedAt** lần đầu publish, **không clear** khi unpublish để giữ history — design choice: muốn reset publish date thì admin xóa+tạo lại), `DELETE /api/admin/blog/{id}` (hard delete; created_by/updated_by/author_id/category_id ON DELETE SET NULL từ DDL). **2 admin-extras ngoài plan**: `GET /api/admin/blog` (filter `isPublished` qua `JpaSpecificationExecutor<BlogPost>`, paginated, sort createdAt DESC — admin thấy cả draft) và `GET /api/admin/blog/{id}` (by-id không guard isPublished) — cần thiết cho admin Edit page vì BE public `getBySlug` chặn draft. `BlogPostMapper` MapStruct embed `categoryId/Slug/Name` + `authorId/Name` (cả 2 có thể null do FK SET NULL khi category/admin bị xóa); `BlogCategoryMapper` đơn giản. 5 DTOs (Response×2 + 3 Request); **không thêm ErrorCode mới** — `BLOG_POST_NOT_FOUND` + `BLOG_CATEGORY_NOT_FOUND` + `SLUG_ALREADY_EXISTS` + `ADMIN_NOT_FOUND` đã có từ P1-1. `mvn clean compile` pass (100 source files). | 13 files mới (`module/blog/{controller×2,service×2,mapper×2,repository×2,dto×5}`) |
| 2026-05-21 | **Phase 2 — Auth Expansion (4/4)**: `P2-1 OAuth2 Google` — `POST /api/auth/oauth2/google {idToken}` → decode JWT payload (DEV stub, no signature verify) → upsert user (provider=GOOGLE) → issue JWT; `P2-2 Phone OTP` — `POST /api/auth/otp/send {phone}` → 6-digit OTP via Redis TTL 300s (SMS log in DEV) + rate limit `otp_rate:{phone}` INCR max 3/10min; `POST /api/auth/otp/verify {phone,otp}` → compare + DEL → passwordless upsert user → JWT; `P2-3 Email` — `POST /api/auth/forgot-password {email}` → anti-enumeration (always 200) + 32-byte URL-safe base64 token → Redis 1h TTL + email link, `POST /api/auth/reset-password {token,newPassword}` → verify token + bcrypt update + single-use delete; `P2-4 Caching` — `@Cacheable` on `ProductService.getActiveBySlug()`, `listAll()`, `BlogService.getPublishedBySlug()`, `listAll()`, `CategoryService.listAll()` + `@CacheEvict(allEntries=true)` on all admin writes; Redis cache TTL per resource: products 5min, categories 1h, blog_posts 5min. **New files**: `CacheConfig.java` (RedisCacheManager + per-cache TTL), `EmailService`/`Impl`, `SmsService`/`Impl`, OTP/ForgotPassword DTOs, `@Named` helpers in service impls. **Modified**: `AuthServiceImpl` (5 new methods), `UserRepository` (findByPhone), `SecurityConfig` (permitAll `/api/auth/**` endpoints), service impls (@Cacheable/@CacheEvict). `mvn clean compile` pass (127 files). | 6 files mới (`config/CacheConfig.java`, `notification/{service,impl}`, auth DTOs) · auth/service/impl + configs cập nhật |
| 2026-05-21 | **Phase 3-2 — Payment Integration (VNPay)**: `POST /api/payments/vnpay/create` — create VNPay payment URL for order (TreeMap-sorted URL-encoded params, HMAC-SHA512 signature per 2.1.0 spec, amount×100 convention, txnRef=UUID 16char); `GET /api/payments/vnpay/ipn` — server-to-server callback handler, verify hash, idempotent order status update (PENDING→CONFIRMED if responseCode "00", else CANCELLED). **New files**: `PaymentController`, `VNPayService`/`Impl`, `CreatePaymentRequest`, `PaymentUrlResponse`. **Modified**: `SecurityConfig` (permitAll `/api/payments/**`), `application.yml` (`app.payment.vnpay.*` config). IPN signature verification prevents tamper. `mvn clean compile` pass. | 4 files mới (`payment/{controller,service,impl,dto×2}`) · SecurityConfig cập nhật |
| 2026-05-21 | **Phase 4 — Observability & Real-time (2/2)**: `P4-1 Monitoring` — `spring-boot-starter-actuator` + `micrometer-registry-prometheus` enable `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus` endpoints (Prometheus scrape-ready); `P4-2 WebSocket` — `spring-boot-starter-websocket` + `WebSocketConfig` (STOMP /ws endpoint with SockJS, SimpleBroker /topic, /app prefix), `ApplicationEventPublisher` → `@EventListener` pattern: `OrderPlacedEvent` → `WebSocketOrderListener.onOrderPlaced()` broadcasts `OrderResponse` to `/topic/orders` realtime when user/guest places order; exception handling ensures WebSocket failure doesn't break order creation flow (log warn only). **New files**: `WebSocketConfig.java`, `OrderPlacedEvent.java`, `WebSocketOrderListener.java`. **Modified**: `pom.xml` (actuator + prometheus deps), `application.yml` (actuator endpoints expose), `OrderServiceImpl` (publishEvent after save), `SecurityConfig` (permitAll `/ws/**`). `mvn clean compile` pass. | 3 files mới (WebSocket config + event + listener) · pom.xml, SecurityConfig, OrderServiceImpl cập nhật |

---

**These guidelines are working if:** business logic stays in Service, Controllers stay thin, every write goes through the 4-step flow, and entity changes trace back to schema changes in `db/migration/`.
