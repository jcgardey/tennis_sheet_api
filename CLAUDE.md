# CLAUDE.md

Backend of **Tennis Sheet**, a web app for managing court reservations at a tennis club. The frontend lives in the sibling repo `../tennis_sheet` (Next.js) and reaches this API through its own `/api/*` proxy.

## Stack

- Java 25, Spring Boot 4 (`spring-boot-starter-webmvc`, Data JPA), Maven wrapper
- PostgreSQL 15 at runtime, schema managed by Flyway
- H2 is on the classpath only so `@DataJpaTest` can use an embedded DB
- Jackson 3 (Boot 4): `ObjectMapper` comes from `tools.jackson.databind`, but annotations such as `@JsonFormat` and `@JsonProperty` are still `com.fasterxml.jackson.annotation`
- No Lombok: entities have explicit getters and setters

## Commands

```bash
docker compose up -d tennis_sheet_db   # start only Postgres (uses .env)
./mvnw spring-boot:run                 # API on http://localhost:8080
./mvnw test                            # all tests
./mvnw test -Dtest=ReservationServiceTest            # one class
./mvnw test -Dtest=ReservationServiceTest#methodName # one method
./mvnw clean package -DskipTests       # build the jar
```

- Config comes from `.env` (see `.env.example`): `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_HOST`, `DB_PORT`, `APP_PORT`, `JWT_SECRET` (required, Base64 key of at least 32 bytes: `openssl rand -base64 32`), `JWT_EXPIRATION` (seconds, default 36000), and `ADMIN_EMAIL`/`ADMIN_PASSWORD` for the seeded admin (`ADMIN_PASSWORD` has no default: without it no admin is seeded). `application.properties` imports it with `spring.config.import=optional:file:.env[.properties]`, so you don't need to export anything. To run the app locally against the compose DB, use `DB_HOST=localhost`.
- `TennisSheetApplicationTests` (`@SpringBootTest`) connects to the real Postgres from `.env`, so start the DB before you run the full suite.
- `requests.http` holds sample requests (VS Code REST Client). Some of them are stale: `/api/courts/{id}/matches` does not exist, and most requests now need an `Authorization: Bearer` header.

## Architecture

Package `com.gardey.tennis_sheet`, layered as **Controller → Service → Repository → Model**:

- `controllers/`: thin REST controllers that delegate to services.
- `services/`: business rules and validation. Entity ↔ DTO mapping happens here by hand, in private `mapToResponseDTO` methods. Annotate with `@Transactional`, using `readOnly = true` for queries.
- `repositories/`: Spring Data `JpaRepository` interfaces. Use derived query names (`existsByName`, `findByEmailIgnoreCase`), or JPQL `@Query` for anything more complex.
- `models/`: JPA entities, each with a `protected` no-arg constructor, a constructor for creation and one that also takes the id (used by tests).
- `dtos/`: Java **records**, named `CreateXRequestDTO`, `UpdateXRequestDTO` or `XDTO` (responses). `BasicCourtDTO` is the shared `{id, name}` court shape.
- `exceptions/`: domain exceptions plus `GlobalExceptionHandler` (`@RestControllerAdvice`), which returns `ErrorResponse {timestamp, status, message}`. Business-rule errors map to **400** and `ResourceNotFoundException` maps to **404**. When you add a new exception, also add its handler.
- `config/SecurityConfig` + `security/`: JWT authentication, see *Authentication* below.
- `config/WebConfig`: **adds the `/api` prefix to every `@RestController` automatically**, so never write `/api` in `@RequestMapping`. It also configures CORS for `http://localhost:3000`.

Use constructor injection everywhere (no `@Autowired` fields).

## Authentication

- Stateless JWT (HS256, JJWT). `POST /api/auth/login {email, password}` returns `{accessToken, tokenType, expiresIn, user}`. `GET /api/auth/me` returns the current user (`CurrentUserDTO`).
- `security/TokenService` issues and parses tokens (`sub` = user id, plus `email` and `roles` claims). `services/AuthService` checks credentials and then calls `TokenService`, so new login methods (e.g. Google) only need to verify their own credential and reuse it.
- `security/JwtRequestFilter` authenticates `Authorization: Bearer` requests, reloading the user with `UserRepository.findWithPersonById`. Invalid or expired tokens, and missing or disabled users, leave the request unauthenticated. `SecurityConfig` builds the filter, so don't make it a `@Component`.
- **Users** (`user_accounts`): 1:1 with `Person`, login by the person's email. `password_hash` is nullable for future external providers. `utils/Initializer` seeds the admin on startup.
- **Roles** (`ADMIN`, `COACH`, `PLAYER`) aren't stored: `User.getRoles()` derives them from `isAdmin` and the person's `PlayerProfile`/`CoachProfile`, so a user can be player and coach at once.
- **Rules** (`SecurityConfig`): login is public, `/api/auth/me` needs any authenticated user, and **everything else requires `ROLE_ADMIN`** for now. To open endpoints to coaches or players, add specific rules before `anyRequest()`.
- 401 and 403 from the filter chain are written as `ErrorResponse` JSON by `security/JsonAuthErrorHandler`. Bad credentials and disabled users map to 401 `"Invalid credentials"` in `GlobalExceptionHandler`.

## Domain

- **Court**: a unique `name`.
- **Person**: name, email (unique, case-insensitive check in the service) and phone. Every person always gets a `PlayerProfile`. If `isCoach` is set, they also get a `CoachProfile` (`colorCode`, `hourlyRate`).
- **Reservation**: belongs to one court, has `start`/`end` (`Instant`, UTC), a `type` (`MATCH` | `LESSON`), an optional `description`, players (many-to-many with `PlayerProfile` through `reservation_players`) and an optional `CoachProfile`.
  - The API takes and returns `start` plus `durationMinutes`. The entity stores `end`.
  - `playerIds` and `coachId` in requests are **Person ids**. The service resolves them to profiles with `findByPersonId`.
  - MATCH: players or a description is required, and there is no coach.
  - LESSON: a coach and at least one player are required.
  - Two reservations on the same court must not overlap. Ranges are half-open (`start < otherEnd && end > otherStart`), so back-to-back slots are allowed. Updates exclude the reservation being edited.
  - `GET /api/courts/{id}/reservations?date=YYYY-MM-DD` returns reservations whose start falls within that **UTC** day.
  - New reservations take their `colorCode` from `AppConfiguration` (`MATCH_DEFAULT_COLOR_CODE`).
- **AppConfiguration**: a key/value settings table. Keys are values of the `ConfigurationKey` enum, and the values are seeded by migrations.

## Database & migrations

Every schema change needs a new Flyway migration. Before writing one, read `.claude/rules/migrations.md`.

## Testing

- Controllers: `@WebMvcTest(XController.class)` + `@MockitoBean` for the service + `MockMvc`. Add `@WithApiSecurity` (loads the real `SecurityConfig`) and `@WithMockUser(roles = "ADMIN")` to call admin-only endpoints.
- Services: plain unit tests with `@ExtendWith(MockitoExtension.class)`, `@Mock` repositories and `@InjectMocks`.
- Repositories: `@DataJpaTest` against embedded H2, with migrations applied.
- Use AssertJ for assertions. Test names follow `method_Condition_ShouldResult`.
- Add or update tests next to any behavior change.
