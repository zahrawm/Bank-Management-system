# Bank Management System

A banking backend built as microservices with Java and Spring Boot. Users can sign up, log in, open accounts, deposit, withdraw and transfer money.

## Architecture

```mermaid
flowchart LR
    Client --> Gateway[api-gateway :8082]
    Gateway --> Auth[auth-service :8081]
    Gateway --> Account[account-service :8080]
    Auth --> AuthDB[(auth-db)]
    Account --> AccountDB[(account-db)]
    Gateway -. looks up services .-> Eureka[eureka-server :8761]
    Auth -. registers .-> Eureka
    Account -. registers .-> Eureka
```

- **api-gateway:** the single entry point. It routes each request to the right service by its path.
- **eureka-server:** service discovery. Services register here, and the gateway finds them by name.
- **auth-service:** sign-up, login and admin endpoints. It creates the JWT.
- **account-service:** accounts and money. It checks the JWT itself.

## Tech stack

Java 21, Spring Boot 4.2.0, Spring Cloud Gateway, Eureka, Spring Security with JWT, PostgreSQL 16, JUnit 5, Mockito, Docker Compose, GitHub Actions.

## Run it

You need Docker.

```bash
git clone -b microservices https://github.com/zahrawm/Bank-Management-system.git
cd Bank-Management-system
cp .env.example .env
docker compose up -d --build
```

Before the last command, set `DB_USERNAME`, `DB_PASSWORD` and `JWT_SECRET` in `.env`. Give the services about a minute to register, then use `http://localhost:8082`. The Eureka dashboard is at `http://localhost:8761`.

## Main endpoints

| Request | Who can use it |
|---|---|
| `POST /api/users` (sign up) | Anyone |
| `POST /api/auth/login` | Anyone |
| `/api/users/me` | Logged-in user |
| `/api/admin/**` | ADMIN only |
| `/api/accounts/**` | Logged-in user |

## Design decisions

- Passwords are hashed with BCrypt.
- The account owner comes from the token, not from the request.
- Transfers use `@Transactional` and pessimistic locking.
- Money uses `BigDecimal`.

## Tests

GitHub Actions runs the auth-service and account-service tests on every push and pull request.