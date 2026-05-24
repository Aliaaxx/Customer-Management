# Customer Management App

A small full-stack customer management app: a **Spring Boot REST API** backed by SQLite, and a **Java Swing desktop client** that talks to it over HTTP.

## Project structure

```
Customer-Management/
├── backend/                    # Spring Boot API — layered architecture
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/orderking/customermanagement/
│       │   ├── CustomerManagementApplication.java
│       │   ├── controller/     HTTP layer (REST)
│       │   ├── service/        business logic
│       │   ├── repository/     data access (JPA)
│       │   ├── entity/         domain / persistence model
│       │   ├── config/         cross-cutting (CORS)
│       │   └── exception/      API error handling
│       └── resources/
│           ├── application.properties
│           └── schema.sql
│
├── desktop/                    # Swing client — layered architecture
│   ├── pom.xml
│   └── src/main/java/com/orderking/desktop/
│       ├── Main.java           entry point
│       ├── ui/                 presentation (frames, dialogs)
│       ├── api/                infrastructure (HTTP client)
│       └── model/              domain DTOs
│
└── README.md
```
Maven build output (`target/`) is git-ignored and recreated on each build.

The backend owns persistence (`customers.db` is created when you run the API). The desktop app has no database; it only calls the API.

## Run the backend

**Requirements:** Java 17+, Maven

```bash
cd backend
mvn spring-boot:run
```

The API listens on **http://localhost:8080**.

Endpoints:

| Method | Path | Description |
|--------|------|-------------|
| GET | `/customers?page=0&size=20&sort=id,asc` | List customers (paginated) |
| GET | `/customers/{id}` | Get one customer |
| POST | `/customers` | Create customer |
| PUT | `/customers/{id}` | Update customer |
| DELETE | `/customers/{id}` | Delete customer |

**Pagination query parameters** (zero-based page index):

| Parameter | Default | Description |
|-----------|---------|-------------|
| `page` | `0` | Page number |
| `size` | `20` | Items per page |
| `sort` | `id` | Sort field and direction, e.g. `name,asc` |

**Search / filter query parameters** (partial match, case-insensitive; combinable with pagination):

| Parameter | Description |
|-----------|-------------|
| `search` | Match **name**, **email**, or **phone** |
| `name` | Filter by name only |
| `email` | Filter by email only |
| `phone` | Filter by phone only |

Examples:

- `GET /customers?search=jane&page=0&size=10`
- `GET /customers?email=gmail.com&page=0&size=10`

**Unique fields:** `email` and `phone` must be unique (phone is optional; blank phone is stored as `null`). Duplicate create/update returns **409** with field errors.

> Uniqueness is enforced in the API on every create/update.

Example response:

```json
{
  "content": [ { "id": 1, "name": "Jane Doe", "email": "jane@example.com", "phone": "555-0100", "createdAt": "..." } ],
  "page": 0,
  "size": 20,
  "totalElements": 25,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

## Run the desktop app

**Requirements:** Java 11+, Maven

Start the backend first, then:

```bash
cd desktop
mvn package
java -jar target/customer-desktop-1.0.0.jar
```

The window loads customers from the API on startup. Use **Refresh** to reload the table.

## How they communicate

```
┌─────────────────┐     HTTP/JSON      ┌──────────────────────────┐
│  desktop/       │  ───────────────►  │  backend/                │
│  Swing UI       │  localhost:8080    │  Spring Boot REST API    │
│  CustomerApiClient                   │  CustomerController      │
└─────────────────┘                    └──────────┬───────────────┘
                                                  │ JPA
                                                  ▼
                                       ┌──────────────────────────┐
                                       │  SQLite (customers.db)   │
                                       └──────────────────────────┘
```

1. **Desktop → API:** `CustomerApiClient` uses Java 11 `HttpClient` to send JSON (serialized with Gson) to `http://localhost:8080/customers`.
2. **API → database:** Spring Data JPA reads and writes the `customers` table in SQLite.
3. **API → desktop:** Responses are JSON (customer objects; list calls return a Spring Data `Page` with a `content` array). The desktop parses JSON with Gson and fills the table.
4. **CORS:** The backend allows browser-style origins on `localhost` and `127.0.0.1` (configured in `CorsConfig`) so a future web client can call the same API.

If the backend is not running, the desktop app shows an error dialog when it cannot connect.
