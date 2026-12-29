# GateKeeper — API Management & Smart Gateway Platform

\<p align="center">   \<strong>A Multi-Tenant API Management and Intelligent Gateway Platform\</strong> \</p>

\<p align="center">   Manage APIs, control access, route requests and monitor API traffic through a centralized platform. \</p>

---

## Overview

**GateKeeper** is a microservices-based API Management and Smart Gateway platform designed to simplify how organizations register, manage, secure and monitor their APIs.

The platform follows a multi-tenant architecture where organizations can manage their own API routes through dedicated tenant administration, while a centralized control plane handles platform-level management.

GateKeeper aims to provide a unified solution for API routing, authentication, traffic control and analytics.

## Architecture

````mermaid
flowchart TB
    U[Client / Frontend] --> AM[API Management Service]
    U --> SG[Smart Gateway Service]

    AM --> SQL[(MySQL / TiDB)]
    AM --> K[Apache Kafka]

    SG --> AM
    SG --> R[(Redis)]
    SG --> K

    K --> AN[Analytics Service]
    AN --> M[(MongoDB)]

    U -->|View Insights| AM
</mermaid>

### Microservices

| Service | Responsibility | Port |
|---|---|---:|
| API Management Service | Organization management, tenant administration, API route configuration and authentication | 8081 |
| Smart Gateway Service | API request routing and gateway processing | 8080 |
| Analytics Service | API traffic analytics and event processing | 8082 |
| Frontend | Management dashboard and user interaction | Static |

## Key Features

### 1. Multi-Tenant Management
- Organization registration and management.
- Tenant administrator creation.
- Organization-level access management.
- Separate API route configuration for tenants.

### 2. API Management
- Centralized API route registration.
- HTTP method and public path configuration.
- Target service URL configuration.
- Route activation and deactivation.

### 3. Smart Gateway
- Centralized API request routing.
- JWT-based authentication integration.
- Redis integration for gateway-related data and traffic controls.
- Request processing and forwarding.

### 4. Analytics
- API request monitoring.
- Success and failure tracking.
- Request latency insights.
- Tenant and route-level analytics.

### 5. Event-Driven Architecture
- Apache Kafka integration.
- Gateway configuration event processing.
- Communication between platform services through events.

## Technology Stack

| Category | Technologies |
|---|---|
| Backend | Java, Spring Boot |
| Security | Spring Security, JWT |
| Database | MySQL, TiDB, MongoDB |
| Caching | Redis |
| Messaging | Apache Kafka |
| ORM | Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| Frontend | HTML, CSS, JavaScript |
| Build Tool | Maven |
| Containerization | Docker |
| API Testing | Postman |
| Version Control | Git, GitHub |

## Project Structure

```text
GateKeeper/
│
├── ApiManagementService/
│   └── ApiManagmentService/
│       ├── src/
│       ├── Dockerfile
│       └── pom.xml
│
├── SmartGatewayService/
│   └── SmartGatewayService/
│       ├── src/
│       ├── Dockerfile
│       └── pom.xml
│
├── AnalyticsService/
│   └── AnalyticsService/
│       ├── src/
│       ├── Dockerfile
│       └── pom.xml
│
├── Gatekeeper-frontend/
│   ├── index.html
│   ├── styles.css
│   └── app.js
│
├── README.md
└── IMPLEMENTATION-NOTES.md
````

## Getting Started

### Prerequisites

Install the following tools:

- JDK 21
- Maven
- Docker Desktop
- MySQL
- MongoDB
- Redis
- Apache Kafka
- Git

### Clone Repository

```bash
git clone https://github.com/AkashKothari30/GateKeeper.git

cd GateKeeper
```

### Run API Management Service

```bash
cd ApiManagementService/ApiManagmentService

./mvnw spring-boot:run
```

### Run Smart Gateway Service

```bash
cd SmartGatewayService/SmartGatewayService

./mvnw spring-boot:run
```

### Run Analytics Service

```bash
cd AnalyticsService/AnalyticsService

./mvnw spring-boot:run
```

On Windows Command Prompt, use `mvnw.cmd` instead of `./mvnw`.

**Note:** Configure the required database, Kafka and Redis connection properties before starting the services.

## Configuration

Use environment variables for sensitive configuration instead of committing credentials.

Example configuration:

```properties
DB_URL=your_database_url
DB_USERNAME=your_database_username
DB_PASSWORD=your_database_password

JWT_SECRET=your_jwt_secret

GATEKEEPER_KAFKA_SERVERS=your_kafka_bootstrap_server

GATEKEEPER_REDIS_HOST=your_redis_host
GATEKEEPER_REDIS_PORT=your_redis_port
GATEKEEPER_REDIS_PASSWORD=your_redis_password

GATEKEEPER_MONGO_URI=your_mongodb_connection_string
```

Never commit passwords, API keys, JWT secrets or database credentials to GitHub.

## API Testing

APIs can be tested using Postman.

Example authentication endpoint:

```http
POST /api/auth/login
Content-Type: application/json
```

Example request:

```json
{
  "username": "your_username",
  "password": "your_password"
}
```

Use the returned JWT token for endpoints that require authentication.

Refer to the backend controller mappings for the complete API endpoint list.

## Deployment

The project is designed for cloud deployment using containerized microservices.

| Component              | Deployment               |
| ---------------------- | ------------------------ |
| Frontend               | Vercel                   |
| API Management Service | Render                   |
| Smart Gateway Service  | Planned cloud deployment |
| Analytics Service      | Planned cloud deployment |
| Relational Database    | TiDB Cloud               |
| NoSQL Database         | MongoDB Atlas            |
| Redis                  | Upstash                  |
| Messaging              | Managed Kafka            |

Deployment availability depends on the respective providers' free-tier limits.

## Security Considerations

- JWT-based authentication.
- Role-based access control.
- Tenant-level access separation.
- Externalized application secrets.
- Centralized API access management.

## Project Goals

GateKeeper is being developed to demonstrate:

- Microservices architecture.
- Multi-tenant application design.
- API gateway development.
- Secure authentication and authorization.
- Event-driven communication using Kafka.
- Distributed caching using Redis.
- API traffic monitoring and analytics.
- Containerization and cloud deployment.

## Author

**Akash Kothari**

GitHub: [@AkashKothari30](https://github.com/AkashKothari30)

---

\<p align="center">
&#x20; \<strong>GateKeeper — One Platform. Every API. Full Control.\</strong>
\</p>
