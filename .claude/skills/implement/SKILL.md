---
name: implement
description: Workflow for implementing a change in the Tennis Sheet API, from branch to pull request. Use when building a feature, fixing a bug or refactoring code in this repo.
---

# Implement a change (API)

Follow the steps in order.

## 1. Branch

- Start from an up-to-date `main`.
- Name it `feature/<short-name>` or `fix/<short-name>`.
- If there are uncommitted changes that aren't part of the task, leave them alone and never commit them.

## 2. Commits

- Small commits, one logical change each.
- Short, descriptive message with a prefix: `feat:`, `fix:`, `refactor:` or `chore:`.

## 3. Tests

- Add or update the tests for the change.
- Start the database with `docker compose up -d tennis_sheet_db`, since the full suite needs it, then run `./mvnw test`. It must pass before moving on.
- If the database can't be started, run the tests that don't need it and say which ones weren't run.

## 4. Code review

- Run `/code-review` on the branch and fix the real problems.
- If that changed any code, run the tests again.

## 5. Pull request

- Push the branch and open the PR against `main` with `gh pr create`.
- Brief title.
- Description of 2 bullets at most, focused on changes to endpoints or the database schema if there are any.

If the task also needs frontend changes, they go in their own branch and PR in `../tennis_sheet`.
