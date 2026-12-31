# Student Management API Specification

## 1. Objective
Develop a simple Spring Boot REST API to manage students.

## 2. Student Fields
- `id`: Long (automatically generated)
- `name`: String
- `age`: Integer
- `email`: String

## 3. API Endpoints

| Method | Endpoint         | Description       |
|--------|------------------|-------------------|
| POST   | `/students`      | Add student       |
| GET    | `/students`      | Get all students  |
| GET    | `/students/{id}` | Get student by ID |
| DELETE | `/students/{id}` | Delete student    |

## 4. Business Rules
- **RULE-001:** Student name is mandatory and must contain 3–30 characters.
- **RULE-002:** Student age must be between 18 and 60, inclusive.
- **RULE-003:** Student email is mandatory and must contain a valid email address.
- **RULE-004:** Duplicate email addresses are not allowed. Email comparison is case-insensitive.
- **RULE-005:** Student ID must be automatically generated and unique.
- **RULE-006:** If a student ID does not exist, GET and DELETE must return HTTP 404.
- **RULE-007:** An invalid or rejected request must not change existing student records.

## 5. Expected HTTP Status Codes
- Successful creation: `201`
- Successful retrieval: `200`
- Successful deletion: `204`
- Invalid input: `400`
- Student not found: `404`
- Duplicate email: `409`

## 6. Testing Requirements
- Write integration tests using JUnit 5 and MockMvc.
- Cover every rule ID.
- Include the rule ID in each test display name.
- Test minimum and maximum age boundaries.
- Test values immediately outside the allowed boundaries.
- Verify that rejected requests do not change existing records.
- Derive expected results from this specification.
