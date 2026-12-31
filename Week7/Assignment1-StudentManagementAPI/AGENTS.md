# AI Agent Instructions

## 1. General
- Read `SPEC.md` before starting development.
- Follow all requirements in `SPEC.md`.
- Use Java 17 and Spring Boot.
- Keep the implementation simple and beginner-friendly.

## 2. Architecture
Use three layers:
- `StudentController`: REST endpoints.
- `StudentService`: Business logic.
- `StudentRepository`: In-memory `ArrayList` storage.

Create a `Student` model class.

## 3. Coding Rules
- Use constructor injection.
- Use meaningful names.
- Keep methods simple.
- Do not introduce unnecessary dependencies.
- Do not use a database.
- Do not add unnecessary design patterns.

## 4. Testing Rules
- Use JUnit 5 and MockMvc.
- Write integration tests.
- Cover all rule IDs in `SPEC.md`.
- Include rule IDs in test display names.
- Test both sides of validation boundaries.
- Verify database/storage state after rejected requests.
- Never derive expected values from implementation code.

## 5. Restrictions
- Do not modify `SPEC.md`.
- Do not add requirements that are not in `SPEC.md`.
- Do not over-engineer the application.
- Do not modify production code when asked only to write tests.
- Do not change assertions merely to make tests pass.
- Do not claim tests passed without running them.

## 6. Final Report
Report:
- Files created.
- Business rules implemented.
- Number of tests executed.
- Passed and failed tests.
- Any specification violations.
