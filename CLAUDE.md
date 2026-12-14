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

- Config comes from `.env` (see `.env.example`): `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_HOST`, `DB_PORT`, `APP_PORT`. `application.properties` imports it with `spring.config.import=optional:file:.env[.properties]`, so you don't need to export anything. To run the app locally against the compose DB, use `DB_HOST=localhost`.
- `TennisSheetApplicationTests` (`@SpringBootTest`) connects to the real Postgres from `.env`, so start the DB before you run the full suite.
- `requests.http` holds sample requests (VS Code REST Client). Some of them are stale: `/api/courts/{id}/matches` and `/api/auth/login` do not exist.

## Architecture

Package `com.gardey.tennis_sheet`, layered as **Controller → Service → Repository → Model**:

- `controllers/`: thin REST controllers that delegate to services.
- `services/`: business rules and validation. Entity ↔ DTO mapping happens here by hand, in private `mapToResponseDTO` methods. Annotate with `@Transactional`, using `readOnly = true` for queries.
- `repositories/`: Spring Data `JpaRepository` interfaces. Use derived query names (`existsByName`, `findByEmailIgnoreCase`), or JPQL `@Query` for anything more complex.
- `models/`: JPA entities, each with a `protected` no-arg constructor, a constructor for creation and one that also takes the id (used by tests).
- `dtos/`: Java **records**, named `CreateXRequestDTO`, `UpdateXRequestDTO` or `XDTO` (responses). `BasicCourtDTO` is the shared `{id, name}` court shape.
- `exceptions/`: domain exceptions plus `GlobalExceptionHandler` (`@RestControllerAdvice`), which returns `ErrorResponse {timestamp, status, message}`. Business-rule errors map to **400** and `ResourceNotFoundException` maps to **404**. When you add a new exception, also add its handler.
- `config/WebConfig`: **adds the `/api` prefix to every `@RestController` automatically**, so never write `/api` in `@RequestMapping`. It also configures CORS for `http://localhost:3000`.

Use constructor injection everywhere (no `@Autowired` fields).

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

- `spring.jpa.hibernate.ddl-auto=none`: **every schema change needs a new Flyway migration** in `src/main/resources/db/migration`, named `V{n}__snake_case_description.sql` (the next one is `V11`).
- Never edit a migration that has already been applied. Add a new one instead.
- Migrations run on **both Postgres (app) and H2 (`@DataJpaTest`)**, so stick to portable SQL and avoid engine-specific syntax.

## Testing

- Controllers: `@WebMvcTest(XController.class)` + `@MockitoBean` for the service + `MockMvc`.
- Services: plain unit tests with `@ExtendWith(MockitoExtension.class)`, `@Mock` repositories and `@InjectMocks`.
- Repositories: `@DataJpaTest` against embedded H2, with migrations applied.
- Use AssertJ for assertions. Test names follow `method_Condition_ShouldResult`.
- Add or update tests next to any behavior change.
