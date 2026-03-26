# 🛒 E-Commerce Microservices Backend

A production-style e-commerce backend built with **Spring Boot microservices**, **API Gateway**, **Kafka event streaming**, **Redis caching**, **PostgreSQL**, **Docker**, and **Kubernetes**.

## 🏗️ Architecture

```
Client
  │
  ▼
┌─────────────────┐
│   API Gateway   │  ← Spring Cloud Gateway (port 8080)
│   (Port 8080)   │
└────────┬────────┘
         │ routes to
    ┌────┴──────────────────────────┐
    │                               │
    ▼            ▼                  ▼               ▼
┌──────────┐ ┌──────────┐  ┌──────────────┐ ┌─────────────┐
│  User    │ │ Product  │  │    Order     │ │   Payment   │
│ Service  │ │ Service  │  │   Service    │ │   Service   │
│ :8081    │ │  :8082   │  │    :8083     │ │    :8084    │
│ JWT Auth │ │  Redis   │  │  Kafka pub   │ │  Kafka pub  │
└──────────┘ └──────────┘  └──────────────┘ └─────────────┘
                                  │                  │
                            Kafka Topics             │
                         ┌────────┴──────────────────┘
                         ▼
                ┌─────────────────┐
                │  Notification   │
                │    Service      │  ← Kafka consumer
                │     :8085       │
                └─────────────────┘
```

## 🚀 Services

| Service | Port | Tech | Responsibility |
|---------|------|------|----------------|
| API Gateway | 8080 | Spring Cloud Gateway | Single entry point, routing, CORS |
| User Service | 8081 | Spring Boot, JWT, PostgreSQL | Registration, login, auth |
| Product Service | 8082 | Spring Boot, Redis, PostgreSQL | Catalog, inventory, search |
| Order Service | 8083 | Spring Boot, Kafka, PostgreSQL | Order lifecycle management |
| Payment Service | 8084 | Spring Boot, Kafka, PostgreSQL | Payment processing, refunds |
| Notification Service | 8085 | Spring Boot, Kafka | Email/SMS notifications via events |

## ⚡ Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 17+
- Maven 3.9+

### Run with Docker Compose

```bash
git clone https://github.com/YOUR_USERNAME/ecommerce-microservices.git
cd ecommerce-microservices

docker-compose up -d
```

All services will start automatically. Wait ~60 seconds for full startup.

### Verify Services

```bash
curl http://localhost:8080/api/users/health
curl http://localhost:8080/api/products/health
curl http://localhost:8080/api/orders/health
curl http://localhost:8080/api/payments/health
```

## 📡 API Reference

### Authentication
```bash
# Register
POST /api/users/register
{
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "password": "password123"
}

# Login
POST /api/users/login
{
  "email": "john@example.com",
  "password": "password123"
}
```

### Products
```bash
GET  /api/products                    # List all (paginated)
GET  /api/products/{id}               # Get by ID (Redis cached)
GET  /api/products/search?q=laptop    # Full-text search
GET  /api/products/category/electronics
POST /api/products                    # Create product
PUT  /api/products/{id}               # Update product
```

### Orders
```bash
POST /api/orders                      # Create order (triggers Kafka event)
GET  /api/orders/{orderId}            # Get order
GET  /api/orders/user/{userId}        # Get user's orders
PUT  /api/orders/{orderId}/status     # Update status
PUT  /api/orders/{orderId}/cancel     # Cancel order
```

### Payments
```bash
POST /api/payments/process            # Process payment
GET  /api/payments/order/{orderId}    # Get payment by order
PUT  /api/payments/{paymentId}/refund # Refund payment
```

## 🔄 Event-Driven Flow

```
1. POST /api/orders        → Order created
                           → Kafka: "order-created" topic
                           → Notification Service sends confirmation email

2. POST /api/payments/process → Payment processed
                              → Kafka: "payment-events" topic
                              → Order Service updates order status
                              → Notification Service sends payment receipt

3. PUT /api/orders/status  → Status updated
                           → Kafka: "order-status-changed" topic
                           → Notification Service sends shipping update
```

## ☸️ Kubernetes Deployment

```bash
# Apply all configs
kubectl apply -f k8s/

# Check pods
kubectl get pods

# Check services
kubectl get services
```

## 🗂️ Project Structure

```
ecommerce-microservices/
├── api-gateway/              # Spring Cloud Gateway
├── user-service/             # Auth + JWT
├── product-service/          # Catalog + Redis cache
├── order-service/            # Orders + Kafka publisher
├── payment-service/          # Payments + Kafka publisher
├── notification-service/     # Kafka consumer → email
├── k8s/                      # Kubernetes manifests
│   ├── user-service.yaml
│   └── services.yaml
├── scripts/
│   └── init.sql              # DB initialization
├── docker-compose.yml
└── README.md
```

## 🔑 Key Technical Highlights

- **API Gateway** — Centralized routing, CORS, and load balancing via Spring Cloud Gateway
- **JWT Authentication** — Stateless auth in User Service, token validated at gateway
- **Redis Caching** — Product lookups cached to reduce DB load
- **Kafka Event Streaming** — Decoupled async communication between Order, Payment, and Notification services
- **Kubernetes** — Deployment manifests with health probes, resource limits, and K8s Secrets
- **Multi-DB** — Each service owns its own PostgreSQL database (database-per-service pattern)
- **Docker multi-stage builds** — Optimized images using Maven build + JRE runtime layers

## 📚 Tech Stack

`Spring Boot 3.2` `Spring Cloud Gateway` `Spring Security` `JWT` `Apache Kafka` `Redis` `PostgreSQL` `Docker` `Kubernetes` `Maven` `Java 17`

## 📄 License

MIT License
