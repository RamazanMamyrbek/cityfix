---
name: skillmate-java-backend
description: Implements and reviews Java Spring Boot REST backend code for TourHive in the architectural and naming style of RamazanMamyrbek/SkillMate-backend. Use for project bootstrapping, entities, DTOs, repositories, services, controllers, MapStruct, Spring Security, business workflows, tests, refactoring, migrations, and API design.
---

# SkillMate-Inspired Java Backend Engineering

## 1. Purpose and source of truth

Build the **TourHive backend from scratch** as a maintainable, production-oriented Spring Boot modular monolith. The Flutter application is a legacy functional reference, not an API or database contract. Implement the backend independently first; Flutter migration happens later.

Style reference: https://github.com/RamazanMamyrbek/SkillMate-backend (reviewed on 2026-10-17, branch `main`). Emulate its readable, explicit layered Java style **without reproducing its security, testing, or operational weaknesses**.

Precedence for every implementation task:
1. Current user instructions and the corresponding approved `docs/` specification, acceptance criteria, and architectural decisions.
2. Repository `AGENTS.md` and this skill.
3. Existing TourHive code conventions, once established.
4. SkillMate as a stylistic reference, never as a dependency.

Do not invent business rules, endpoints, entities, or feature scope that are not approved in `docs/`. If documents do not exist yet, work only on explicitly requested scaffolding or propose assumptions clearly before implementing irreversible architecture.

## 2. Style extracted from SkillMate

Preserve these recognizable choices:
- Java 21, Spring Boot, Maven wrapper (`mvnw` / `mvnw.cmd`), Spring MVC, Spring Data JPA, PostgreSQL.
- Conventional explicit layers: `controllers`, `services`, `services/<domain>/impl`, `repositories`, `entities`, `dto`, `mappers`, `exceptions`, `configurations`, `spec`.
- Domain subpackages under layers, for example `controllers/tours`, `services/tours`, `repositories/tours`, `mappers/tours`.
- Thin `@RestController` classes using `@RequiredArgsConstructor`, constructor injection via `private final` fields, `ResponseEntity<T>`, `@Valid` and `@Validated`.
- A service interface such as `TourService`, with `@Service` `TourServiceImpl implements TourService` for ordinary feature services. A tiny internal utility does not need a useless interface.
- Service-level transactions, usually class-level `@Transactional(readOnly = true)` and method-level `@Transactional` for writes.
- Java `record`s for immutable request and response DTOs. Name them `TourCreateRequestDto`, `TourUpdateRequestDto`, `TourResponseDto`, etc.
- MapStruct interfaces with `@Mapper(componentModel = "spring")`, clear methods (`toResponseDto`, `toEntity`, `updateEntity`) and `@MappingTarget` for patch/update flows.
- JPA entities with Lombok `@Getter`, `@Setter`, `@NoArgsConstructor`, restrained use of `@Builder`, and explicit relations and column constraints.
- `JpaRepository<Entity, Id>`, derived queries, `@Query` only as needed; `JpaSpecificationExecutor`/Specification for multi-filter search.
- A small `BaseEntity` for audit fields, custom domain exceptions, one `@RestControllerAdvice`, consistent API error DTO.
- Springdoc/OpenAPI `@Tag`, `@Operation`, and descriptions of nontrivial responses.
- Clear method names, explicit conditions, small private validation helpers, readable stream usage, no needless frameworks.

Use English for source code, Java identifiers, filenames, API fields, machine error codes and commit messages; use Russian for product requirements, specifications and decision logs in `docs/`. Avoid comments inside Java code unless explaining a non-obvious invariant that cannot be expressed cleanly.

## 3. Target technology and architectural boundaries

Preferred baseline (pin compatible, supported versions during scaffolding rather than copying SkillMate's old versions verbatim):
- Java 21 LTS; Spring Boot; Maven; Spring Web; Spring Security; Bean Validation.
- Spring Data JPA / Hibernate; PostgreSQL; Flyway with SQL migrations.
- MapStruct and Lombok; springdoc-openapi; JUnit 5, Mockito, Spring Boot Test, Testcontainers (PostgreSQL).
- MinIO or other S3-compatible object storage; SMTP/email provider when needed.
- Docker Compose for local dependencies; actuator health checks; structured application logs; GitHub Actions CI.
- WebSocket/STOMP and push delivery only when their approved feature milestones require them.

**One deployable Spring Boot application**, not a premature microservice system. The package layout should feel like SkillMate while enforcing domain boundaries via service contracts. Do not introduce Kafka, Eureka, Gateway, CQRS, event sourcing, Redis, microservices or complex abstraction layers without a documented need.

Suggested Java package root: `com.tourhive.backend`. Confirm the chosen group/package during initial scaffolding; do **not** use `ru.skillmate` in TourHive.

Example structure (illustrative, not a feature implementation order):

```text
src/main/java/com/tourhive/backend/
  TourHiveApplication.java
  annotations/validation/
  configurations/security/
  controllers/{auth,users,tours,bookings,friendships,chats,reviews,notifications,moderation}/
  dto/{auth,users,tours,bookings,...}/{request,response}/
  dto/common/
  dto/errors/
  entities/{users,tours,bookings,...}/
  entities/BaseEntity.java
  exceptions/handler/
  mappers/{users,tours,bookings,...}/
  repositories/{users,tours,bookings,...}/
  services/{users,tours,bookings,...}/
  services/{users,tours,bookings,...}/impl/
  spec/
src/main/resources/
  application.yaml
  application-local.yaml
  application-test.yaml
  db/migration/V1__initial_schema.sql
src/test/java/com/tourhive/backend/
infra/docker-compose.yaml
AGENTS.md
.agents/skills/skillmate-java-backend/SKILL.md
docs/
```

Create package directories only when there is actual code to put in them. Treat module names and business nouns as provisional until `docs/` approves them.

### TourHive V1.3 scope: Swagger-first, zero payments

- The user must be able to run the Java backend locally and exercise newly implemented REST endpoints via `http://localhost:8080/swagger-ui/index.html` without Flutter.
- After EP-0001 expose health and OpenAPI; after EP-0002 configure real Swagger Bearer authorization; after EP-0003 and EP-0004 support CRUD tours and complete join/accept/cancel flows in Swagger.
- Local Docker Compose runs PostgreSQL, optional MinIO for media, and Mailpit for email verification without external SMTP. In-app notifications work without FCM credentials; the FCM sender is added only in the notification epic and is optional for local flow.
- If demo fixtures are needed, generate real PostgreSQL records through a clearly opt-in, idempotent local-only seeding mechanism. Never ship demo accounts/credentials to production or hard-code test passwords in git.
- COMMERCIAL tours may have a numeric price, currency, business verification and terms; requests/acceptance are participation workflows only. **Do not build payment APIs, services, entities, state machines, SDK integrations, mock payment success, checkout, payment links, webhooks, refunds, commissions or payment providers in V1.**
- Keep Swagger/OpenAPI contracts accurate for each EP, and follow the smoke-test criteria in `docs/IMPLEMENTATION_PLAN.md`. Do not create a separate Swagger demo file.

## 4. HTTP/API conventions

- Prefer `/api/v1/...` and consistent plural nouns, subject to the approved API specification.
- `GET` reads, `POST` creates or performs state-changing commands, `PUT` replaces, `PATCH` partially updates, `DELETE` deletes/cancels as documented.
- Use `200` for reads/updates, `201` for creation (include a `Location` header when appropriate), `204` for successful empty deletes, and accurate 4xx errors.
- Controllers only: parse HTTP input, validate, obtain the authenticated principal, delegate to service, return DTO/status. No direct repository access, entity mutation, transaction orchestration, or storage calls.
- `@RequestBody @Valid SomeRequestDto request`; constrain path/query parameters via validation; avoid unwieldy `@RequestParam` lists for complex writes.
- Public collection endpoints are paginated and bounded. If following SkillMate's 1-based API page convention, translate to Spring Data's zero-based `PageRequest` in one consistent place and test boundary cases. Never leave `size` unbounded.
- JSON request and response schemas must be stable, predictable and independent of JPA entities. Never return entities or password hashes.
- Date/time: use typed `LocalDate` for tour calendar dates, `Instant` or `OffsetDateTime` for timestamps (UTC), and explicit time zones for trip scheduling. Price = `BigDecimal` plus ISO currency; never a formatted string.
- Use `@Tag` and `@Operation` consistently. Maintain OpenAPI definitions as mobile integration contracts.
- Use one response pagination type, e.g. `PageResponseDto<T>`; document sorting and default page sizes.

## 5. Service layer and business workflows

- Declare methods in the feature interface and implement them in its `impl` package.
- Use constructor injection only; `@RequiredArgsConstructor` is preferred.
- Mark read-only service operations appropriately and write operations transactionally.
- Domain invariants belong in services and database constraints, **not** in Flutter/client-side code.
- Identify the acting user from verified server-side identity. Never trust request-provided `userId`, `organizerId`, or `senderId` to authorize mutations.
- Before update/delete/accept/decline, check resource existence, ownership/participant membership, user status and permitted state transition.
- Return intentional domain exceptions (`ResourceNotFoundException`, `AccessDeniedException`, `ConflictException`, `BusinessRuleException`) with meaningful safe messages.
- Make external side effects (email, push, object storage cleanup) happen after a successful database commit where possible; consider an outbox/retry approach only where reliability warrants it.
- Avoid N+1 reads, loading whole tables to count or filter, and keeping transactions open during remote I/O.
- Keep methods short; split genuinely independent operations into descriptive private helpers or cooperating services.

### TourHive-specific critical invariants

These are engineering safety constraints; the exact workflow/state names must be approved in `docs/`:

1. A tour has an authoritative organizer, capacity, lifecycle state and correctly typed dates.
2. Participation requests/bookings have explicit status transitions. Invalid repeated, conflicting, or unauthorized transitions must fail predictably.
3. Acceptance cannot exceed capacity under concurrent requests. Enforce in a database transaction with a tested locking strategy (`@Version`, pessimistic locking or atomic update as appropriate), plus relevant uniqueness constraints.
4. Repeated client requests must not create duplicate participation records. Introduce idempotency where necessary for applications and bookings.
5. Cancelling a tour must consistently affect applications, participants and notifications; define retention/soft deletion where historical records matter.
6. Friend requests, chats, media access, reviews and notifications enforce participant/recipient access, moderation and blocking.
7. Reviews must follow verified eligibility rules (e.g. completed trip), once the product specification defines them. Rating must never be fake data.
8. Admin/moderation access is separately authorized and audited. Never use only a UI-visible "admin" flag.

## 6. Persistence design

- Use PostgreSQL as the source of truth, normalized relational tables and explicit foreign keys, check constraints, indexes and uniqueness constraints.
- Every schema change goes through versioned Flyway SQL (`V1__...sql`, `V2__...sql`); `spring.jpa.hibernate.ddl-auto=validate` outside isolated throwaway experiments. Never rely on `update` for production.
- Prefer explicit columns with `nullable`, sizes, unique constraints and `EnumType.STRING`; review enum migrations for compatibility.
- Keep entities separate from API DTOs; default lazy fetching where appropriate and use intentional fetch joins/entity graphs/projections.
- Define `equals`/`hashCode` safely for JPA proxies and persistence identity; never include collections/bi-directional relationships. Avoid `@Data` on entities.
- If using a `BaseEntity`, use robust auditing (`@CreatedDate`, `@LastModifiedDate`, `AuditorAware`) with a system actor fallback. Do not copy SkillMate's unguarded `SecurityContextHolder` access from lifecycle hooks.
- Persist timestamps in UTC, establish consistent DB and application timezone policy, and write migrations for constraints as well as tables.
- Design pagination/indexes together; write query tests for nontrivial filtering.

## 7. Mapping, DTO and validation

- Prefer records for API models; separate create/update/response models; no generic `Map<String,Object>` request bodies for stable APIs.
- Use Jakarta Bean Validation (`@NotNull`, `@NotBlank`, `@Size`, `@Email`, `@Min`, `@Positive`, valid date ranges via class-level or service validation).
- Prefer `@Mapper(componentModel = "spring")`; use `@Mapping` for differing property names and IDs, `@MappingTarget` to update managed entities. For fields set by the server (id, owner, role, createdAt, approval status), explicitly ignore client values.
- MapStruct helpers are for deterministic transformations, not database lookups, permission checks or business transactions.
- Do not use `Optional.get()` without proof of presence or perform unsafe enum parsing without validation.
- Do not expose internal IDs when a public opaque ID is required by the approved API design.

## 8. Exceptions and security

- Centralize exception translation with `@RestControllerAdvice`. Use one stable error shape: `timestamp`, `status`, `code`, `message`, `path`, optional `fieldErrors` and `requestId`.
- Distinguish validation (400), unauthenticated (401), forbidden (403), not found (404), conflict (409), rate limit (429) and server failure (500). Do not collapse every error into 400 or leak exception messages/stack traces to clients.
- Adopt Spring Security with explicit public and protected routes, authenticated principal and appropriate authorization at service boundaries.
- For native mobile authentication, prefer short-lived bearer access tokens plus rotating, revocable refresh credentials securely stored by clients; detail the precise design in an approved auth ADR before implementation. Use secure password hashing, account verification and reset-token expiry/rate limits.
- Do not copy SkillMate's cookie-based JWT refresh implementation blindly; avoid insecure CSRF/CORS combinations, unrotated long-lived refresh tokens and unchecked `getAuthorities()` behavior.
- All secrets, tokens, SMTP credentials, JWT signing keys and storage credentials must come from environment/secret management; never place real secrets or fallback secrets in Git, source files or Compose.
- No public-by-default uploaded content. Validate actual content type and file size, authorize downloads, and use private S3/MinIO buckets with signed or proxied access.
- Implement rate limiting for login, account recovery, contact flows and spam-prone actions as needed. Protect private user data and account deletion workflows.
- Never log passwords, access tokens, refresh credentials or private message contents.

## 9. Testing and delivery standards

For each implemented vertical slice, include:
- Unit tests for domain rules and service outcomes (success, invalid inputs, forbidden action, state conflict).
- MVC/security tests checking HTTP statuses and authorization boundaries.
- PostgreSQL integration tests with Testcontainers for repositories, Flyway and transactions; prefer real PostgreSQL over H2 when DB semantics matter.
- Concurrency tests for capacity/booking acceptance and duplicate request handling.
- API examples/OpenAPI updates and migration checks.
- A minimal Docker Compose stack for app dependencies, with non-production example credentials in ignored `.env` and a committed `.env.example` with placeholders.
- Maven verify through `./mvnw verify` or `mvnw.cmd verify` on Windows; GitHub Actions compile/test checks once CI is configured.

Never claim tests passed unless actually run. Report command, result and any environment limitations.

## 10. Implementation protocol (follow for every task)

1. **Read**: `AGENTS.md`, this skill, `docs/TECHNICAL_SPECIFICATION.md`, `docs/IMPLEMENTATION_PLAN.md`, ADRs if any, current package structure and nearby implementations.
2. **Scope**: identify a single cohesive vertical slice, acceptance criteria, security implications, data changes and impacted APIs. Do not build the whole system in one giant generation.
3. **Design**: propose or confirm endpoints/DTOs, entity relationships, status transitions, permissions, migration and test cases. Do not invent unsupported product behavior.
4. **Implement** in an ordered set: Flyway migration → entity/repository → DTO → MapStruct → service interface/impl → controller/OpenAPI → exceptions/security → tests.
5. **Verify**: run formatter/compilation and relevant tests, check Spring context, generated MapStruct mappings, migration against PostgreSQL and unauthorized access.
6. **Review** for concurrency, security, N+1, null handling, transaction boundaries, backward compatibility and accidental secrets.
7. **Deliver**: concise English change summary with changed paths, verified commands/results, unresolved risks and next logical task. Prefer only files changed by the request; never make unrelated sweeping refactors.

### Which approach should the agent choose?

- **New feature:** use complete vertical slice and tests; update OpenAPI/spec if necessary.
- **New table/field:** write Flyway migration first; align entity, DTO, mapper, service, test.
- **Existing behavior bug:** write or reproduce a failing regression test, fix the smallest layer, rerun tests.
- **Authentication/authorization:** require a security review and negative test cases before considering the feature complete.
- **Booking/state transition:** model invariants, transaction/locking/idempotency and concurrent tests first.
- **Pure refactoring:** preserve API and behavior, use tests to verify no regressions.
- **No approved product spec yet:** prepare safe project scaffolding or draft design proposals, not fabricated production features.

## 11. Definition of Done

A task is complete only when the approved acceptance criteria are satisfied; its API is documented; DTO validation, ownership checks and error handling are correct; schema migrations are repeatable; applicable automated tests pass; no credentials are embedded; no accidental JPA N+1 or insecure data exposure is introduced; and the implementation adheres to this skill's SkillMate-inspired structure.

## 12. Deliberate improvements over the reference repository

Do **not** reproduce the following reference patterns:
- `ddl-auto: update` used instead of tracked DB migrations.
- Default signing secret, Docker Compose credentials, real SMTP credentials or exposed storage passwords in committed config.
- Broadly public `/api/resources/**` without per-file authorization.
- Untested security/token refresh/session flows or undocumented access control.
- Loading entire tables for counts, returning all records from unbounded endpoints, or trusting client-supplied ownership IDs.
- Incomplete/disabled WebSocket configuration, commented-out unfinished features in production paths, missing unit/integration tests.
- Error messages that expose internal exception details.

**Copy SkillMate's clarity, not its bugs.**

## 13. Dynamic search and filtering — Aqyly Turaq Specification pattern

For new multi-filter listing/search endpoints, follow the **entity-specific Specification + entity-specific SpecificationBuilder** style found in the Aqyly Turaq backend. This section specifies the search implementation style only; all other rules in this skill, especially authorization, DTOs, transactions, pagination, and tests, remain unchanged.

### Required structure

For each searchable entity `X`:

- `XSearchCriteria` — a typed DTO containing optional query filters (`String search`, IDs, enums, lists, `Instant createdFrom/createdTo`, `Boolean includeDeleted`, etc.). Bind a GET filter object with `@ModelAttribute`; expose pagination through `Pageable` and document query parameters in OpenAPI.
- `XSpecification` — a separate class containing **static** `Specification<X>` factory methods: `hasId`, `hasStatus`, `nameLike`, `search`, `createdFrom`, `createdTo`, `notDeleted`, and other entity-specific methods as needed. For an absent optional value (null, blank string, empty collection), a factory returns **null**. For a present value it returns a Criteria API predicate.
- `XSpecificationBuilder` — a separate, **non-generic** fluent builder for this entity. It maintains a `Specification<X> spec`, exposes `withXxx(value)` methods, and has `build()`. A `withXxx` calls the matching static factory, checks for null, adds it via `spec = spec.and(s)`, then returns `this`. Do **not** replace these per-entity builders with a shared `SpecificationBuilder<T>` or move all composition into `XSpecification.build(criteria)`.
- `XRepository` — extends both `JpaRepository<X, ID>` and `JpaSpecificationExecutor<X>`.
- `XServiceImpl` — constructs the specification via a readable `new XSpecificationBuilder().withXxx(...).withYyy(...).build()` chain, appends mandatory access restrictions, then calls `repository.findAll(spec, pageable)` and maps to response DTOs.
- `XController` — accepts filter DTO and `Pageable`, delegates to the service; never assembles predicates in the controller.

Use the existing TourHive `spec/` package and domain subpackages for both classes (for example, `spec/tours/TourSpecification.java` and `spec/tours/builder/TourSpecificationBuilder.java`). Do not reorganize unrelated packages. Match the project's Spring Data version; Aqyly Turaq initializes with `Specification.where(null)`, while a newer version may require `Specification.unrestricted()` or another compatible neutral specification.

### Reference implementation style

`XSpecification` owns independent predicates. This example follows the real `BlockListSpecification` pattern, with entity names adapted to a generic `Tour`:

```java
public final class TourSpecification {

    public static Specification<Tour> hasOrganizerId(Long organizerId) {
        if (organizerId == null) return null;
        return (root, query, cb) ->
                cb.equal(root.get("organizer").get("id"), organizerId);
    }

    public static Specification<Tour> titleLike(String title) {
        if (title == null || title.isBlank()) return null;
        String like = "%" + title.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("title")), like);
    }
}
```

`XSpecificationBuilder` composes them and returns `this` from each `withXxx()` method. This is the defining Aqyly Turaq pattern:

```java
public class TourSpecificationBuilder {

    private Specification<Tour> spec = Specification.where(null);

    public TourSpecificationBuilder withOrganizerId(Long organizerId) {
        var s = TourSpecification.hasOrganizerId(organizerId);
        if (s != null) spec = spec.and(s);
        return this;
    }

    public TourSpecificationBuilder withTitle(String title) {
        var s = TourSpecification.titleLike(title);
        if (s != null) spec = spec.and(s);
        return this;
    }

    public Specification<Tour> build() {
        return spec;
    }
}
```

The code above is an **illustrative adaptation**, not a TourHive feature requirement: add these fields only when the approved TourHive specification requires them. Use the equivalent neutral-spec initialization supported by the target Spring Data version. Imports follow normal Java conventions and are omitted only for brevity in this skill example.

Service usage:

```java
var spec = new TourSpecificationBuilder()
        .withOrganizerId(criteria.organizerId())
        .withTitle(criteria.title())
        .build();

spec = spec.and(mandatoryVisibilitySpecification);

return tourRepository.findAll(spec, pageable)
        .map(tourMapper::toResponseDto);
```

`mandatoryVisibilitySpecification` above represents an actual server-derived authorization/visibility predicate, **not** a placeholder to use as-is. Build it from the authenticated principal, approved business rules, and relevant entity relationships; when a user has no access, return no matching records (do not silently remove the access predicate). Do not trust client-supplied owner/organizer IDs as proof of access.

### Predicate and pagination behavior

- Combine **different requested filters with AND** in the builder. When a single search term should check alternative fields (e.g. title **OR** description), implement that OR **inside one factory method** in `XSpecification`, using `cb.or(...)`. Do not OR unrelated filters accidentally.
- Use case-insensitive `LIKE` for substring text searches, equality for IDs/enums/booleans, `IN` for collections, and inclusive `>=` / `<=` for date-time boundaries. Escape `%`, `_`, and the escape character when the requested text is meant to match literally. Validate that `from <= to`.
- Apply entity-specific business defaults deliberately: Aqyly Turaq's `BlockListSpecificationBuilder.withActive(null)` defaults to active; other builders add `notDeleted()` unless explicitly told to include deleted. Do not impose either default on every TourHive entity without an approved requirement.
- Use appropriate joins to filter related entities. In collection-join searches, review duplicate rows and `query.distinct(true)` as in Aqyly Turaq; verify count queries and paging remain correct. Avoid unnecessary joins, N+1 queries, and loading whole tables before filtering.
- Use bounded, database-backed `Pageable` and predictable sorting. Do not copy Aqyly Turaq's special in-memory group-and-page behavior for BlockList/WhiteList into ordinary list endpoints.
- Treat access restrictions (owner, role, tenant, organization, membership, publication/visibility state) as mandatory predicates composed with `AND`, regardless of optional user filters or blank search input.

### Verification

Add repository integration tests against PostgreSQL for: no optional filters; each filter individually; combined AND filters; multi-field OR search; null/blank/empty inputs; enums and date ranges; joins without duplicates; default visibility/soft-delete behavior; correct page totals/sorting; unauthorized users receiving no out-of-scope records. Keep Swagger query parameters discoverable and the response DTO contract unchanged.

**Reference source files from the provided Aqyly Turaq archive:** `auth-service/.../repository/specification/BlockListSpecification.java`, `auth-service/.../repository/specification/builder/BlockListSpecificationBuilder.java`, `auth-service/.../dto/BlockListSearchCriteria.java`, `auth-service/.../repository/specification/VisitorRequestSpecification.java`, `auth-service/.../repository/specification/builder/VisitorRequestSpecificationBuilder.java`, and `auth-service/.../service/impl/VisitorRequestServiceImpl.java`. These references explain the pattern; do not copy Aqyly Turaq business fields or legacy `javax.persistence` imports into the Java 21 / modern Spring Boot application.
