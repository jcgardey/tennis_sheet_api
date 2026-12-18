---
paths:
  - "src/main/resources/db/migration/**"
  - "src/main/java/com/gardey/tennis_sheet/models/**"
---
# Database migrations

- `spring.jpa.hibernate.ddl-auto=none`: **every schema change needs a new Flyway migration** in `src/main/resources/db/migration`, named `V{n}__snake_case_description.sql`. Use the next number after the highest existing one (compare numbers, not names: `V10` comes after `V9`).
- Never edit a migration that has already been applied. Add a new one instead.
- Migrations run on **both Postgres (app) and H2 (`@DataJpaTest`)**, so stick to portable SQL and avoid engine-specific syntax.
