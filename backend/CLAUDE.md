# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**芋道 ruoyi-vue-pro** — an open-source Chinese rapid-development platform: a Spring Boot multi-module backend providing RESTful APIs for admin/Vue frontends. Java package root is `cn.iocoder.yudao`.

**Branch/runtime gotcha:** the checkout directory is named `master-jdk17`, but the checked-out git branch is `master-jdk25` and the POMs confirm this is the **JDK 25 + Spring Boot 4.x** line (`<java.version>25</java.version>`, `<spring.boot.version>4.1.0` in the root pom, `4.1.1` in `yudao-dependencies`). It is *not* the JDK 17 / Spring Boot 3.x branch. Imports use `jakarta.*`, and Spring Boot 4's `@MockitoBean` (not the removed `@MockBean`).

## Build & Run

Plain Maven — there is **no `mvnw` wrapper**; use a system `mvn` on JDK 25.

```bash
# Full compile of all *enabled* modules; skip tests (matches CI)
mvn -B package -Dmaven.test.skip=true

# Run the backend (the only runnable artifact)
mvn -pl yudao-server -am spring-boot:run
# or run cn.iocoder.yudao.server.YudaoServerApplication directly from the IDE
```

Runtime dependencies for local dev (`local` profile): MySQL on `127.0.0.1:3306` (database `ruoyi-vue-pro-jdk8`, user `root`) and Redis on `127.0.0.1:6379`. Initialize the schema from `sql/mysql/ruoyi-vue-pro.sql` (plus `sql/mysql/quartz.sql` for Quartz).

### Tests

All modules use **JUnit 5 (Jupiter)** with `maven-surefire-plugin` 3.5.3; there is no failsafe plugin and no separate integration-test phase.

```bash
# Whole module (+ its dependencies)
mvn -pl yudao-module-system -am test

# Single test class
mvn -pl yudao-module-system -am test -Dtest=DictDataServiceImplTest

# Single test method
mvn -pl yudao-module-system -am test -Dtest=DictDataServiceImplTest#testCreateDictData_success
```

Classes named `*IntegrationTest` still match surefire's default includes; most are annotated `@Disabled` because they hit real external services.

### Enabling a disabled module

Many modules (`member`, `report`, `mp`, `pay`, `mall`, `erp`, `iot`, `mes`, `wms`, `hrm`, `fms`, `pms`, `oa`, `im`) are commented out by default. To enable one, uncomment it in **both** places — otherwise it compiles but its beans are never scanned:

1. The `<modules>` list in the root `pom.xml`
2. The corresponding `<dependency>` in `yudao-server/pom.xml` (that is what puts it on the app classpath)

## Architecture

### Module topology

```
yudao-dependencies      BOM only — all third-party versions live here, not in child poms
yudao-framework         Reusable Spring Boot starters (yudao-spring-boot-starter-*) + yudao-common
yudao-module-*          Business modules (system, infra, bpm, crm, ai, ...)
yudao-server            The ONLY Spring Boot application — a thin "empty shell" that
                        depends on the modules you want and boots them together
```

`yudao-server` contains essentially only `YudaoServerApplication` (scanning `${yudao.info.base-package}.server` and `...module`) plus its YAML config. Adding a feature normally means editing a module, not the server.

Root pom uses `flatten-maven-plugin` with a shared `${revision}` (`2026.08-jdk25-SNAPSHOT`) instead of hard-coded versions.

`yudao-framework` starters, by concern: `web`, `security`, `mybatis`, `redis`, `mq`, `job`, `excel`, `websocket`, `monitor`, `protection`, `test`, and the biz starters `biz-tenant` (SaaS multi-tenancy) and `biz-data-permission` (row-level data authorization), plus `biz-ip`.

### Standard layout inside a business module

Every `yudao-module-*` follows the same package structure under `cn.iocoder.yudao.module.<name>`:

| Package | Contents |
|---|---|
| `controller/admin/<feature>/` | Admin REST controller; VOs in a nested `vo/` package |
| `controller/app/<feature>/` | User/App REST controller (`AppXxxController`) |
| `service/<feature>/` | `XxxService` interface + `XxxServiceImpl` |
| `dal/dataobject/<feature>/` | `XxxDO` MyBatis-Plus entity |
| `dal/mysql/<feature>/` | `XxxMapper` |
| `dal/redis/<feature>/` | Redis-backed caches (when needed) |
| `convert/<feature>/` | MapStruct `XxxConvert` (optional; see mapping note below) |
| `enums/` | Feature enums, plus module-level `ErrorCodeConstants` and `DictTypeConstants` |
| `api/<feature>/` | Cross-module facade: `XxxApi` interface + `XxxApiImpl` (modules never call each other's Service directly) |
| `job/`, `mq/`, `framework/` | Scheduled jobs, message producers/consumers, module-local infrastructure |

Naming: `XxxController`, `AppXxxController`, `XxxService`/`XxxServiceImpl`, `XxxMapper extends BaseMapperX<XxxDO>`, `XxxDO extends BaseDO` (or `TenantBaseDO` for tenant-scoped tables), and VOs `XxxSaveReqVO` (create+update), `XxxPageReqVO extends PageParam`, `XxxRespVO`, `XxxSimpleRespVO`.

HTTP conventions: `POST /create`, `PUT /update`, `DELETE /delete` and `/delete-list`, `GET /get`, `GET /page`, `GET /list-all-simple`, `GET /export-excel`. Admin endpoints carry `@PreAuthorize("@ss.hasPermission('<module>:<feature>:<action>')")`; app endpoints use `@PermitAll` or `@PreAuthorize("@ss.hasLogin()")`.

### Configuration

`yudao-server/src/main/resources/application.yaml` holds shared config; `application-local.yaml` (active profile `local`) holds datasource, Redis, Quartz, MQ, and third-party keys. Profiles are switched via `spring.profiles.active`. Module-specific settings live under the `yudao:` root (e.g. `yudao.tenant.enable`, `yudao.security.*`, `yudao.codegen.*`).

## Framework Conventions (what to call)

These APIs are defined in `yudao-framework` and used everywhere — reach for them instead of rolling your own.

**Results & errors**
- Controllers return `CommonResult<T>` **explicitly** via the static `success(...)` helper. There is no auto-wrapping — `GlobalResponseBodyHandler` only observes `CommonResult` for access logging. Success code is **0**, not 200.
- `PageResult<T>` wraps `{ total, list }`; `PageParam` supplies `pageNo`/`pageSize` (`PAGE_SIZE_NONE = -1` means "no paging", used by exports) and `PageUtils.getStart(...)` / `buildPageResult(...)` help with in-memory paging.
- Throw business errors with `ServiceExceptionUtil.exception(errorCode, params...)` using `{}` placeholders. `GlobalExceptionHandler` (`yudao-spring-boot-starter-web`) converts everything to `CommonResult` and logs unexpected exceptions as an `ApiErrorLog`.
- Error codes: global HTTP-level codes live in `GlobalErrorCodeConstants` (`[0, 999]`); each business module defines `enums/ErrorCodeConstants` in its own `1-XXX-XXX-XXX` slice of `ServiceErrorCodeRange` (≥ `1_000_000_000`).

**Persistence**
- `BaseDO` supplies `createTime`, `updateTime`, `creator`, `updater`, and logical-delete `deleted`, auto-filled by `DefaultDBFieldHandler`. Extend `TenantBaseDO` instead when the table is tenant-scoped.
- Mappers extend `BaseMapperX<T>` (MyBatis Plus + MyBatis-Plus-Join) and use its `selectPage(PageParam, Wrapper)`, `selectOne(field, value)`, `selectList(...)`, `insertBatch(...)`, `delete(field, value)` defaults.
- Build optional-filter queries with `LambdaQueryWrapperX` / `MPJLambdaWrapperX` and their `*IfPresent` methods (`eqIfPresent`, `likeIfPresent`, `betweenIfPresent`, ...) so null params are skipped. Join paging uses `selectJoinPage(pageParam, D.class, MPJLambdaWrapperX)`.

**Security**
- `@PreAuthorize("@ss.hasPermission('...')")` is backed by the bean registered as `"ss"` (`SecurityFrameworkServiceImpl`), which reads the current user via `PermissionCommonApi`.
- Read the caller with `SecurityFrameworkUtils.getLoginUserId()` (also `getLoginUserNickname()`, `getLoginUserDeptId()`); `WebFrameworkUtils` exposes the raw request/tenant headers.

**Mapping**
- `BeanUtils.toBean(source, Target.class)` is the common DO↔VO path. Use a MapStruct `XxxConvert` interface (`@Mapper`, `INSTANCE = Mappers.getMapper(...)`) when you need `@Mapping` customization. Both patterns coexist in the codebase.

**Multi-tenancy & data permission**
- `@TenantIgnore` skips tenant filtering for a URL or table; `@TenantJob` runs a scheduled job once per tenant. `yudao.tenant.enable` toggles the whole feature.
- `@DataPermission(enable/enable, includeRules, excludeRules)` (default **on**) drives the row-level rule SPI: implement `DataPermissionRule#getTableNames()` + `getExpression(...)`.

## Testing

Base classes live in `yudao-framework/yudao-spring-boot-starter-test`. Pick the lightest one that covers the code under test:

| Base class | Use for | Wiring |
|---|---|---|
| `BaseMockitoUnitTest` | Pure logic / controller delegation | Plain Mockito: `@InjectMocks` + `@Mock` |
| `BaseRedisUnitTest` | Redis-backed logic | Embedded Redis (jedis-mock) |
| `BaseDbUnitTest` | Mapper/Service logic needing SQL | Real H2 in-memory DB |
| `BaseDbAndRedisUnitTest` | Both | H2 + embedded Redis |

The Spring-context bases (`BaseDbUnitTest`, `BaseRedisUnitTest`, `BaseDbAndRedisUnitTest`) activate the `unit-test` profile, boot a `WebEnvironment.NONE` context, and run `/sql/clean.sql` after each test. In these, wire the class under test with `@Import(XxxServiceImpl.class)`, inject the service and mapper with `@Resource` (real beans), and stub other modules' services with **`@MockitoBean`** — Spring Boot 4's replacement for the deprecated `@MockBean`.

Helpers: `RandomUtils.randomPojo(Class, Consumer...)` / `randomPojoList` / `randomString` / `randomLongId` build fixtures; `AssertUtils.assertPojoEquals(expected, actual, ignoreFields...)` compares fields, and `AssertUtils.assertServiceException(() -> call(), ERROR_CODE)` asserts a business error's code and formatted message.

Canonical DB-backed example: `yudao-module-system/.../service/dict/DictDataServiceImplTest.java`. Canonical pure-Mockito example: `yudao-module-infra/.../framework/sms/core/client/impl/AliyunSmsClientTest.java`.
