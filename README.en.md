# SSO Platform

Single Sign-On (SSO) Unified Authentication Platform supporting multiple authentication protocols such as CAS, OAuth2, and OIDC, providing enterprises with a unified identity authentication service.

## Project Overview

SSO Platform is a feature-rich enterprise-grade unified identity authentication system built on Spring Boot 3 using a microservices architecture. The platform integrates multiple mainstream authentication protocols (CAS, OAuth2, OIDC) and supports features such as unified login for multiple applications, single sign-out, and user authorization management.

## Technology Stack

- **Java 17** - Java version
- **Spring Boot 3** - Application framework
- **MyBatis Plus** - ORM persistence framework
- **Redisson** - Redis client
- **Sa-Token** - Authentication and authorization framework
- **Undertow** - High-performance web server

## Module Architecture

```
sso-server/
├── galaxy-admin              # Application startup module
├── galaxy-common            # Common module
│   ├── galaxy-common-core   # Core utilities and constants
│   ├── galaxy-common-mybatis # MyBatis Plus integration
│   ├── galaxy-common-redis  # Redis integration
│   ├── galaxy-common-security # Security authentication integration
│   ├── galaxy-common-support # Extended features (Excel, encryption/decryption, OSS, etc.)
│   └── galaxy-common-web    # Web features (SSE, WebSocket)
├── galaxy-modules           # Business modules
│   ├── galaxy-sso           # SSO core module
│   └── galaxy-system        # System management module
```

## Core Features

### Multi-Protocol Support
- **CAS** - Central Authentication Service protocol
- **OAuth2** - OAuth 2.0 authorization framework
- **OIDC** - OpenID Connect authentication

### Core Functions
- Unified login entry point
- Ticket management (TGT, ST, PGT, PT)
- User authorization management
- Application registration and management
- Single Log-Out (SLO)
- Webhook event push
- Authentication log auditing
- Dashboard analytics

### System Management
- User management
- Role management
- Department management
- Position management
- Dictionary management
- Parameter configuration
- Notifications and announcements

## Quick Start

### System Requirements
- JDK 17+
- MySQL 8.0+
- Redis 6.0+

### Build and Compile

```bash
# Clone the project
git clone https://gitee.com/YanRuiPo/sso-platform.git

# Enter directory
cd sso-platform/sso-server

# Build project
mvn clean package -DskipTests
```

### Configuration Details

Configuration file located at `src/main/resources/application.yml`:

```yaml
server:
  port: 8080

spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/galaxy_sso
    username: root
    password: your_password
  redis:
    host: localhost
    port: 6379
```

### Start the Service

```bash
# Run the main application
java -jar galaxy-admin/target/galaxy-admin.jar
```

Or using Docker:

```bash
docker build -t galaxy-sso galaxy-admin/
docker run -d -p 8080:8080 galaxy-sso
```

## API Endpoints

### Unified Login

```http
POST /sso/login
```

### CAS Ticket Validation

```http
GET /cas/serviceValidate?ticket=ST-xxx&amp;service=https://app.example.com/callback
```

### OAuth2 Authorization

```http
GET /oauth2/authorize?client_id=your_client_id&amp;redirect_uri=https://app.example.com/callback&amp;response_type=code&amp;scope=openid profile
```

### OAuth2 Token

```http
POST /oauth2/token
Content-Type: application/x-www-form-urlencoded

grant_type=authorization_code&amp;code=xxx&amp;redirect_uri=https://app.example.com/callback
```

### OIDC Discovery

```http
GET /oauth2/.well-known/openid-configuration
```

## Application Registration

Register applications via the admin console with the following configuration options:

- Application code (appCode)
- Application name (appName)
- Client ID (clientId)
- Client Secret (clientSecret)
- Service URLs (serviceUrls)
- Authorization scopes (scopes)
- Logout redirect URL (logoutUrl)
- Access Token expiration time
- Refresh Token expiration time

## Security Configuration

- Strict URL validation
- Private IP/local address control
- Allowed protocol restrictions
- Authorization confirmation page
- Authentication failure logging

## License

MIT License

## Contributors

Issues and Pull Requests are welcome!