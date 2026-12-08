# CityFix — Agent Instructions

CityFix is a full-stack academic MVP for Advanced Web Technologies, topic 8: City Service Request and Maintenance Tracking Portal. Build a simple, working application that satisfies the agreed technical specification and can be demonstrated locally.


# Suggested structure

cityfix/
├── backend/
├── frontend/
├── docs/
├── .github/workflows/
├── docker-compose.yml
├── .agents/
├── AGENTS.md
└── README.md

## Development workflow

1. Before changing code, read the applicable repository instructions and inspect the existing code, build configuration, migrations, and tests. Read `docs/TECHNICAL_SPECIFICATION.md` (or the supplied CityFix_TZ.docx) and `docs/IMPLEMENTATION_PLAN.md` if present.
2. The specification defines **what** to build; the implementation plan defines **when**; the project's coding conventions define **how**. If `.agents/skills/skillmate-java-backend/SKILL.md` exists, follow its applicable Java conventions. Do not assume missing files or invent their contents.
3. Implement only the requested task or implementation stage. Build the backend first, then integrate React when the core API is working. Finish attachments, email, tests, deployment, and defense materials according to the implementation plan.
4. Keep the backend independently runnable and verifiable through Swagger after each completed backend stage. Do not modify unrelated files or introduce unrequested product features.
5. Keep the agreed MVP small. If a requirement is unclear or a proposed change would alter scope, roles, or architecture, flag it before implementation. Java/Spring Boot and self-assignment remain subject to instructor approval.

## Architecture and technology

6. Use Java 21, Spring Boot, Maven, Spring Web, Bean Validation, Spring Data JPA, PostgreSQL, Flyway, Spring Security, JWT, and OpenAPI/Swagger. Use React, JavaScript or TypeScript, React Router, and CSS for the frontend. Follow existing build versions and conventions.
7. Use one modular monolith with feature packages for auth, users, requests, catalogs, attachments, and notifications. Within features, follow SkillMate-style layering: thin controllers, service interfaces and implementations, repositories, entities, DTO records, mappers, exceptions, and configurations. Lombok and MapStruct may be used if already established in the project or agreed; do not add them merely for trivial mappings.
8. Persist application data in PostgreSQL. Use Flyway for schema changes and catalog seed data; never modify applied migrations. Store uploaded images in a private local filesystem volume, with metadata in PostgreSQL. Use Spring Mail and Mailpit for local email demonstration.
9. No microservices, Kafka, RabbitMQ, Redis, Kubernetes, MinIO, WebSocket, interactive maps, geocoding, GPS, payments, mobile apps, chat, machine learning, or complex analytics in the MVP. Do not add infrastructure without explicit need and approval.

## CityFix business rules

10. Implement exactly two MVP roles: `CITIZEN` and `EMPLOYEE`. Public registration always creates a CITIZEN. Provision employee demo accounts only in the demo environment. ADMIN and DISPATCHER are out of scope unless explicitly approved.
11. CITIZEN can create requests, read only their own requests, and edit/delete their own unassigned NEW requests. EMPLOYEE can view/filter the queue and claim an unassigned request; only its assigned employee can change its status. Never trust role, citizenId, or employeeId supplied by the client.
12. Use the status workflow `NEW -> ACCEPTED -> IN_PROGRESS -> RESOLVED`. `ACCEPTED` and `IN_PROGRESS` may transition to `REJECTED` with a mandatory explanation. `RESOLVED` and `REJECTED` are terminal. Claiming a request changes NEW to ACCEPTED. Reject conflicting claims and invalid transitions with HTTP 409.
13. Use the five agreed entities: User, Category, District, ServiceRequest, and Attachment. Categories and districts are read-only seeded catalogs. Use explicit foreign keys, constraints and indexes, and optimistic locking on ServiceRequest to prevent conflicting assignments and updates.
14. Validate request title (5–120 characters), description (10–2000), address (5–200), category, and district. Permit at most one optional JPEG/PNG image up to 5 MB. Verify actual content type; generate safe storage keys; authorize attachment access and clean up associated files on deletion. Handle file/DB failures consistently.
15. Send notification emails to the citizen asynchronously after a successful committed assignment or status change. Use bounded retries and log final delivery failure without rolling back the request. No external SMTP credentials are required for the Mailpit demo.

## API, security, and frontend

16. Follow the agreed REST contract under `/api`: auth/register, auth/login, me, categories, districts, requests CRUD, request assignment, status updates, and attachment upload/download (14 method/path combinations). Document schemas and examples in OpenAPI. Preserve API compatibility with the frontend and update both sides when an approved contract changes.
17. Use server-side filtering, search, sorting, and pagination (maximum page size 100). Whitelist supported sort fields. Scope citizen queries to the authenticated owner at the database level. Return consistent DTOs and centralized errors with status, message, and fieldErrors as appropriate.
18. Enforce authorization, ownership, business rules, and transaction safety in services and database constraints, not only in the UI. Hash passwords with BCrypt. Use short-lived Bearer JWTs, keep the frontend token in memory, restrict CORS to configured frontend origins, and document CSRF assumptions. Never expose password hashes, tokens in logs, or credentials in source code.
19. Implement the six routes: `/login`, `/register`, `/requests`, `/requests/new`, `/requests/:id`, and `/staff`. Use reusable components, role-aware navigation, accessible forms, responsive CSS, API loading/error/empty states, and text labels for statuses. Do not simulate backend success or rely on frontend checks for access control.

## Quality and delivery

20. Add migrations, validation, and automated tests with each feature. Use JUnit, MockMvc, and PostgreSQL Testcontainers for relevant integration tests. Cover the 15 agreed test scenarios, including invalid input, access denial, competing assignment, invalid status transitions, attachment validation, district filtering, and SMTP failure. Do not weaken or delete tests to make a build pass.
21. Apply Checkstyle to Java and ESLint to React. Keep controllers thin, avoid duplicated business logic, avoid unnecessary comments, and use meaningful English names. Java code, API identifiers, database fields, and source code comments are in English; product documentation is in Russian unless the instructor requires otherwise.
22. Keep a traceable Git history with focused commits and Pull Requests. Preserve actual review evidence; label self-review honestly. Never commit secrets, generated build artifacts, or production-usable demo credentials. Use environment configuration and `.env.example`.
23. Maintain reproducible Docker Compose setup for frontend, backend, PostgreSQL, and Mailpit, with persistent volumes and health checks. Configure GitHub Actions to build, lint, and run tests. Keep README run and test commands current.
24. For performance validation, follow the specification: use at least 10,000 synthetic requests and compare p95 latency and EXPLAIN ANALYZE before/after the compound index on status, district_id, created_at under equivalent conditions. Use a separate reproducible benchmark setup; never invent measurements or promise an improvement.
25. Preserve academic deliverables: architecture/context, component, deployment and ER diagrams; OpenAPI; ADRs; test/CI evidence; accessibility and OWASP-oriented review; performance findings; license/attributions; individual contribution, AI-use disclosure, limitations, report, and presentation. Do not generate fictional evidence.
26. Before reporting completion, run the relevant checks and tests when possible. Report changed files, commands actually run, test results, and remaining limitations. Never claim unverified success.

Style reference only (if available): https://github.com/RamazanMamyrbek/SkillMate-backend
