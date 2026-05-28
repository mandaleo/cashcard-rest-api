# CashCard REST API

A RESTful API for managing personal cash cards, built with **Kotlin** and **Spring Boot 4**.

This project is my Kotlin implementation of the [Building a REST API with Spring Boot](https://spring.academy/courses/building-a-rest-api-with-spring-boot) course from Spring Academy, which originally uses Java. The goal was to follow the same curriculum while learning how idiomatic Kotlin integrates with the Spring ecosystem.

## Features

- Full CRUD operations for cash cards
- Per-user data isolation — users can only access their own cards
- Pagination and sorting support
- HTTP Basic Authentication with role-based access control (`CARD-OWNER` role required)
- In-memory H2 database with SQL schema initialization
- Comprehensive integration test suite

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.2 |
| Framework | Spring Boot 4 |
| Web | Spring MVC |
| Persistence | Spring Data JDBC + H2 |
| Security | Spring Security |
| Build | Gradle (Kotlin DSL) |
| Testing | JUnit 5, Spring Boot Test, TestRestTemplate |

## API Endpoints

All endpoints require HTTP Basic Auth with the `CARD-OWNER` role.

| Method | Path | Description |
|---|---|---|
| `GET` | `/cashcards/{id}` | Get a single cash card by ID |
| `GET` | `/cashcards` | List all cash cards (paginated, sorted) |
| `POST` | `/cashcards` | Create a new cash card |
| `PUT` | `/cashcards/{id}` | Update an existing cash card |
| `DELETE` | `/cashcards/{id}` | Delete a cash card |

### Pagination & Sorting

The list endpoint supports standard Spring pagination query parameters:

```
GET /cashcards?page=0&size=10&sort=amount,desc
```

Default sort is by `amount` ascending.

## Getting Started

### Prerequisites

- JDK 17+
- No other setup needed — H2 runs in-memory

### Run the application

```bash
./gradlew bootRun
```

### Run tests

```bash
./gradlew test
```

## Test Users

The app ships with three in-memory users for development and testing:

| Username | Password | Role |
|---|---|---|
| `sarah1` | `abc123` | `CARD-OWNER` |
| `kumar2` | `xyz789` | `CARD-OWNER` |
| `hank-owns-no-cards` | `qrs456` | `NON-OWNER` |

### Example requests

```bash
# Get a cash card
curl -u sarah1:abc123 http://localhost:8080/cashcards/99

# Create a cash card
curl -u sarah1:abc123 -X POST http://localhost:8080/cashcards \
  -H "Content-Type: application/json" \
  -d '{"amount": 50.00}'

# List all cards (sorted by amount, descending)
curl -u sarah1:abc123 "http://localhost:8080/cashcards?sort=amount,desc"

# Update a cash card
curl -u sarah1:abc123 -X PUT http://localhost:8080/cashcards/99 \
  -H "Content-Type: application/json" \
  -d '{"amount": 75.00}'

# Delete a cash card
curl -u sarah1:abc123 -X DELETE http://localhost:8080/cashcards/99
```

## Project Structure

```
src/
├── main/
│   ├── kotlin/com/example/cashcard/
│   │   ├── CashcardApplication.kt   # Entry point
│   │   ├── CashCard.kt              # Data class (entity)
│   │   ├── CashCardRepository.kt    # Spring Data JDBC repository
│   │   ├── CashCardController.kt    # REST controller
│   │   └── SecurityConfig.kt        # Spring Security configuration
│   └── resources/
│       ├── application.properties
│       └── schema.sql               # DB schema
└── test/
    ├── kotlin/com/example/cashcard/
    │   ├── CashcardApplicationTests.kt  # Integration tests
    │   └── CashCardJsonTest.kt          # JSON serialization tests
    └── resources/
        └── data.sql                     # Test seed data
```

## Key Kotlin Details

A few things that made this interesting to implement in Kotlin vs. Java:

- `CashCard` is a `data class`, which gives `copy()` for free — used in the PUT handler to produce an updated entity without mutating the original.
- Repository methods return nullable types (`CashCard?`) instead of `Optional<CashCard>`, making null handling more idiomatic.
- The controller uses single-expression functions and `?.let { } ?: ...` chains where it reads clearly.
- Compiler options include `-Xjsr305=strict` for full null-safety interop with Spring's annotations.

## License

This project is for learning purposes, following the Spring Academy curriculum.
