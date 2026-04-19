# ⚡ DreamDev ECommerce Platform

Production-grade multi-vendor e-commerce backend built with **Spring Boot 3**, branded as **DreamDev ECommerce**.

See full CRUD API reference and run guide below.

---

## 🚀 Quick Start

```bash
unzip dreamdev-ecommerce.zip && cd ecommerce
docker compose up --build -d
open http://localhost:8080/swagger-ui.html  # Swagger
open docs/system-design-diagrams.html      # ERD + UML
```

**Default admin:** `admin@ecommerce.com` / `Admin@1234`

---

## 🏗 Architecture

```
┌─────────────────────────────────────────────────────────┐
│                     API GATEWAY / NGINX                  │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│              Spring Boot 3 Application                   │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌───────────┐  │
│  │   Auth   │ │ Product  │ │  Order   │ │  Payment  │  │
│  │Controller│ │Controller│ │Controller│ │Controller │  │
│  └────┬─────┘ └────┬─────┘ └────┬─────┘ └─────┬─────┘  │
│       │            │            │              │         │
│  ┌────▼────────────▼────────────▼──────────────▼─────┐  │
│  │              Service Layer (Business Logic)        │  │
│  │  Auth  │ Product │ Order │ Cart │ Spin │ Vendor   │  │
│  └────────────────────────┬────────────────────────┘  │
│                           │                            │
│  ┌────────────────────────▼────────────────────────┐  │
│  │         Repository Layer (Spring Data JPA)       │  │
│  └────────────────────────┬────────────────────────┘  │
└──────────────────────────┬──────────────────────────────┘
                           │
         ┌─────────────────┴──────────────────┐
         ▼                                    ▼
┌─────────────────┐                ┌─────────────────────┐
│  PostgreSQL 15  │                │     Redis 7          │
│  (Primary DB)   │                │  (Cache / Sessions)  │
└─────────────────┘                └─────────────────────┘
```

---

## 🚀 Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 17+ (for local dev)
- Maven 3.9+

### 1 — Run with Docker (recommended)

```bash
# Clone and enter project
cd ecommerce-platform

# Start everything (Postgres + Redis + App)
docker compose up --build -d

# Watch logs
docker compose logs -f app

# App ready at:
#   API:     http://localhost:8080
#   Swagger: http://localhost:8080/swagger-ui.html
```

### 2 — Run Locally (dev)

```bash
# Start only infrastructure
docker compose up postgres redis -d

# Run app
./mvnw spring-boot:run

# OR with Maven
mvn spring-boot:run
```

---

## 🔑 Default Credentials

| Role  | Email                   | Password    |
|-------|-------------------------|-------------|
| Admin | admin@ecommerce.com     | Admin@1234  |

---

## 📡 API Endpoints

### Authentication
```
POST   /api/v1/auth/register          Register new customer
POST   /api/v1/auth/login             Login → returns JWT
GET    /api/v1/auth/verify-email      Verify email with token
POST   /api/v1/auth/forgot-password   Request password reset
POST   /api/v1/auth/reset-password    Set new password
POST   /api/v1/auth/refresh           Refresh access token
GET    /api/v1/auth/me                Get current user profile
```

### Products (Public)
```
GET    /api/v1/products               List all products (paginated)
GET    /api/v1/products/{id}          Get product details
GET    /api/v1/products/search?q=     Full-text search
GET    /api/v1/products/filter        Filter by category/price/brand
```

### Products (Vendor)
```
POST   /api/v1/products               Create product
PUT    /api/v1/products/{id}          Update product
DELETE /api/v1/products/{id}          Soft-delete product
POST   /api/v1/products/{id}/images   Upload images to S3
GET    /api/v1/products/vendor/my-products
```

### Cart (Customer)
```
GET    /api/v1/cart                   View cart
POST   /api/v1/cart/items             Add item
PATCH  /api/v1/cart/items/{id}        Update quantity
DELETE /api/v1/cart/items/{id}        Remove item
POST   /api/v1/cart/coupon            Apply coupon
DELETE /api/v1/cart/coupon            Remove coupon
DELETE /api/v1/cart                   Clear cart
```

### Orders (Customer)
```
POST   /api/v1/orders/checkout        Place order
GET    /api/v1/orders                 My orders
GET    /api/v1/orders/{id}            Order details
GET    /api/v1/orders/track/{number}  Track by order number
POST   /api/v1/orders/{id}/cancel     Cancel order
```

### Payments
```
POST   /api/v1/payments/initiate      Initiate Paystack payment
GET    /api/v1/payments/verify/{ref}  Verify payment
GET    /api/v1/payments/callback      Paystack redirect callback
```

### Spin Wheel ⭐ (Most Important Feature)
```
POST   /api/v1/spin                   Spin the wheel (24h cooldown)
GET    /api/v1/spin/status            Check if user can spin
```

### Notifications
```
GET    /api/v1/notifications          Get notifications (paginated)
GET    /api/v1/notifications/unread-count
PATCH  /api/v1/notifications/{id}/read
PATCH  /api/v1/notifications/read-all
```

### Vendor
```
POST   /api/v1/vendor/register        Apply as vendor
GET    /api/v1/vendor/profile         My vendor profile
PUT    /api/v1/vendor/profile         Update profile
GET    /api/v1/vendor/{id}            Public vendor profile
```

### Admin
```
GET    /api/v1/admin/dashboard        Metrics overview
GET    /api/v1/admin/vendors          List all vendors
POST   /api/v1/admin/vendors/{id}/approve
POST   /api/v1/admin/vendors/{id}/reject
POST   /api/v1/admin/vendors/{id}/suspend
GET    /api/v1/admin/orders           All orders
PATCH  /api/v1/admin/orders/{id}/status
GET    /api/v1/admin/users            All users
```

---

## 🎰 Free Spin Wheel

Every registered customer gets **one free spin per 24 hours**.

| Prize          | Probability | Reward                        |
|----------------|-------------|-------------------------------|
| 10% Discount   | 30%         | Coupon code (30 days)         |
| Free Shipping  | 25%         | Free shipping coupon           |
| ₦500 Cashback  | 20%         | Added to wallet immediately    |
| 20% Discount   | 15%         | Coupon code (30 days)         |
| ₦1000 Cashback | 8%          | Added to wallet immediately    |
| Try Again!     | 2%          | Better luck next time         |

---

## 🔐 Security

- **JWT** with 24h access tokens + 7-day refresh tokens
- **BCrypt** password hashing (cost factor 12)
- **Role-based access** (CUSTOMER, VENDOR, ADMIN)
- **Method-level security** with `@PreAuthorize`
- CORS configured for all origins (tighten in prod)
- Rate limiting via Resilience4j

---

## 📊 Non-Functional Requirements

| Requirement    | Implementation                              |
|----------------|---------------------------------------------|
| 1M DAU         | HikariCP pool, Redis cache, async processing |
| 10-100 req/s   | Stateless JWT, connection pooling            |
| 99.999% uptime | Docker health checks, DB failover-ready      |
| < 300ms        | Caffeine cache, indexed queries, pagination  |
| Security       | JWT, BCrypt, Spring Security, validation     |

---

## ⚙️ Environment Variables

| Variable           | Default              | Description              |
|--------------------|----------------------|--------------------------|
| DB_URL             | postgres:5432/...    | PostgreSQL JDBC URL      |
| DB_USERNAME        | postgres             | DB username              |
| DB_PASSWORD        | postgres             | DB password              |
| REDIS_HOST         | localhost            | Redis host               |
| JWT_SECRET         | (hardcoded dev key)  | **Change in production** |
| MAIL_USERNAME      | —                    | SMTP email address       |
| MAIL_PASSWORD      | —                    | SMTP app password        |
| PAYSTACK_SECRET_KEY| sk_test_placeholder  | Paystack secret key      |
| AWS_ACCESS_KEY     | —                    | AWS S3 access key        |
| AWS_SECRET_KEY     | —                    | AWS S3 secret key        |

---

## 📁 Project Structure

```
src/main/java/com/ecommerce/
├── config/          AppConfig, SecurityConfig
├── controller/      REST controllers (7 controllers)
├── dto/
│   ├── request/     Input DTOs with validation
│   └── response/    Output DTOs
├── entity/          JPA entities (14 entities)
├── enums/           Role, OrderStatus, PaymentStatus...
├── exception/       Custom exceptions + GlobalHandler
├── repository/      Spring Data JPA repositories
├── security/        JWT, UserPrincipal, Filter
└── service/
    └── impl/        Service implementations
```

---

## 🧪 Testing

```bash
mvn test
```

---

Built with ❤️ — production-grade, fintech-quality Spring Boot API.
