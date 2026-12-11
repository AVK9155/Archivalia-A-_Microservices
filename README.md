# Archivalia — Microservices Library Management System

**Archivalia** is a cloud-native, Service-Oriented Architecture (SOA) Library Management System built with **Spring Boot**, **Spring Cloud**, **Netflix Eureka**, **OpenFeign**, and **JWT Authentication**. It demonstrates domain-driven microservice decomposition, centralized API Gateway security, client-side load balancing, inter-service communication, and automated testing.

---

## Architecture Overview

```text
  [ Web Portal (:5500) / Postman ]
                 |
                 v
     [ API Gateway (:8080) ]  <--- JWT AuthFilter + CORS Dedupe + LoadBalancer (lb://)
          |      |      |
          |      |      +------------------------------+
          v      v                                     v
   [ Book Service ]  <--- OpenFeign --->  [ Borrow Service (:8082) ]  <--- OpenFeign --->  [ Fine Service (:8083) ]
   (:8081 & :8084)                             |                                                 |
         |                                     v                                                 v
   H2: bookdb                            H2: borrowdb                                      H2: finedb
                                                                                       (+ Notification Logs)
                 \_________________  _________________  _________________/
                                   v                  v
                          [ Eureka Discovery Server (:8761) ]
```

---

## Microservices & Ports

| Service | Port(s) | Database | Responsibility |
|---|---|---|---|
| **Eureka Server** | `8761` | — | Dynamic service registry & discovery |
| **API Gateway** | `8080` | — | Single entry point, JWT `AuthFilter`, routing, client-side load balancing |
| **Book Service** | `8081`, `8084` | `jdbc:h2:mem:bookdb` | Book catalog CRUD, inventory tracking, JWT login, load-balanced dual instances |
| **Borrow Service** | `8082` | `jdbc:h2:mem:borrowdb` | Borrow/return orchestration via OpenFeign, per-user borrow limits |
| **Fine Service** | `8083` | `jdbc:h2:mem:finedb` | Late-return fine calculation (Rs. 5/day), payment/waiver, automated email notifications |
| **Frontend Portal** | `5500` | — | Modern web UI (`frontend/index.html`) |

---

## Key Features

- **JWT Authentication & RBAC:** Stateless HMAC-SHA256 JWT tokens validated at the API Gateway (`AuthFilter`) with role-based access control (`ADMIN` vs `USER`). Unauthenticated requests return `401 Unauthorized`; unauthorized role actions return `403 Forbidden`.
- **100% CRUD + Client-Side Load Balancing:** Full Create, Read, Update, and Delete across all domain services, with `lb://BOOK-SERVICE` round-robin load balancing across ports `8081` and `8084` (verifiable via `/api/books/loadbalance-info` and `X-Served-By-Port` header).
- **Inter-Service Communication (OpenFeign):** `borrow-service` checks availability and updates book stock on `book-service`, and automatically creates fines on `fine-service` for overdue returns.
- **Per-User Borrow Limits:** Configurable limits in `borrow-service` (`borrow.max-active-limit: 3`, `borrow.max-times-per-book: 2`) enforced with `400 Bad Request` responses and inspectable via `GET /api/borrow/limit/{userId}`.
- **Automated Fine & Overdue Email Notifications:** Scheduled `@Scheduled` sweep + immediate fine creation alerts in `fine-service` using `spring-boot-starter-mail` (with `SIMULATED` fallback logged to `notification_logs` when SMTP is disabled locally).
- **Database-per-Service Pattern:** Isolated H2 in-memory schemas (`bookdb`, `borrowdb`, `finedb`) with H2 consoles enabled.

---

## Quick Start

### Prerequisites
- Java 17+ (tested on Java 17 / Java 21)
- Apache Maven 3.9+
- Node.js (for `npx serve` frontend)

### Start All Services (One-Click PowerShell)
```powershell
.\start-all.ps1
```

### Verify Live System (10 Automated Checks)
```powershell
.\verify-all.ps1
```

### Stop All Services
```powershell
.\stop-all.ps1
```

---

## Testing (Unit, Integration & Contract)

Each domain microservice includes **Unit** (`Mockito`), **Integration** (`@SpringBootTest` + `MockMvc` + H2), and **Contract** (`@WebMvcTest`) tests:

```powershell
# Book Service (9 tests: Unit + Integration + Contract)
cd book-service && mvn test

# Borrow Service (5 tests: Unit + Integration)
cd borrow-service && mvn test

# Fine Service (6 tests: Unit + Integration + Contract)
cd fine-service && mvn test
```

---

## Demo Credentials & Key Endpoints

- **Admin:** `admin` / `admin123` (`ROLE: ADMIN`)
- **Student User:** `user` / `user123` (`ROLE: USER`)

| Action | Method & Endpoint | Notes |
|---|---|---|
| Login | `POST /api/auth/login` | Returns JWT token |
| Books CRUD | `GET/POST/PUT/DELETE /api/books` | `POST/PUT/DELETE` require `ADMIN` |
| Load Balance Info | `GET /api/books/loadbalance-info` | Alternates `8081` ↔ `8084` |
| Borrow Book | `POST /api/borrow` | Calls `BOOK-SERVICE` via Feign |
| Return Book | `PUT /api/borrow/return/{id}` | Restores stock; creates fine if overdue |
| Borrow Limits | `GET /api/borrow/limit/{userId}` | Active & per-book borrow limits |
| Trigger Fine Emails | `POST /api/fine/notifications/send` | Sends overdue + pending fine notices |
| Notification Logs | `GET /api/fine/notifications/history` | Lists dispatched email notifications |

---

## Postman Collection
Import `Archivalia_Postman_Collection.json` into Postman to run all authentication, RBAC, CRUD, Feign, and load-balancing requests.
