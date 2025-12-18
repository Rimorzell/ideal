# Customer Portal (Mini-CRM)

An internal web application for managing customers with secure authentication, role-based access control, and comprehensive audit logging.

## Features

- **User Authentication**: Secure session-based authentication with BCrypt password hashing
- **Role-Based Access Control (RBAC)**: Three roles - ADMIN, STAFF, VIEWER
- **Customer Management**: Full CRUD operations with search, filtering, and pagination
- **Address Management**: Multiple addresses per customer with type classification
- **Audit Logging**: Comprehensive tracking of all security and data changes
- **Account Security**: Login lockout after failed attempts, admin password reset

## Architecture

```
com.example.customerportal
├── config/           # Spring configuration (Security, Web)
├── controller/       # MVC controllers
├── service/          # Business logic layer
├── repository/       # Data access layer (Spring Data JPA)
├── domain/           # JPA entities and enums
├── dto/              # Form/request DTOs
├── exception/        # Custom exceptions and handlers
└── util/             # Utility classes
```

### Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                    Presentation Layer                        │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐ │
│  │ Thymeleaf   │  │ Controllers │  │ Spring Security     │ │
│  │ Templates   │  │ (MVC)       │  │ (Auth/RBAC)         │ │
│  └─────────────┘  └─────────────┘  └─────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Business Logic Layer                      │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────┐ │
│  │ CustomerService │  │ UserService     │  │ AuditService│ │
│  └─────────────────┘  └─────────────────┘  └─────────────┘ │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Data Access Layer                         │
│  ┌─────────────────────────────────────────────────────────┐│
│  │          Spring Data JPA Repositories                    ││
│  └─────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Database (PostgreSQL)                     │
│  ┌─────────┐  ┌───────────┐  ┌───────────┐  ┌───────────┐  │
│  │ users   │  │ customers │  │ addresses │  │audit_logs │  │
│  └─────────┘  └───────────┘  └───────────┘  └───────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## Tech Stack

- **Java 21** with Spring Boot 3.2
- **Spring Security** (session-based authentication, CSRF protection)
- **Spring Data JPA** with Hibernate
- **PostgreSQL 15+** database
- **Flyway** for database migrations
- **Thymeleaf** with Bootstrap 5 for frontend
- **Maven** for build management

## Prerequisites

- Java 21 or higher
- Docker and Docker Compose (for PostgreSQL)
- Maven 3.9+

## Quick Start

### 1. Start the Database

```bash
docker-compose up -d
```

### 2. Build the Application

```bash
mvn clean package -DskipTests
```

### 3. Run the Application

```bash
mvn spring-boot:run
```

Or run the JAR directly:

```bash
java -jar target/customer-portal-1.0.0-SNAPSHOT.jar
```

### 4. Access the Application

Open your browser and navigate to: http://localhost:8080

**Default Admin Credentials:**
- Username: `admin`
- Password: `admin123`

> **Important:** Change the default admin password immediately in production!

## Configuration

### Application Properties

Key configuration options in `application.yml`:

```yaml
# Database
spring.datasource.url: jdbc:postgresql://localhost:5432/customerportal
spring.datasource.username: customerportal
spring.datasource.password: customerportal

# Security settings
app.security.max-failed-attempts: 5        # Lock after N failures
app.security.lockout-duration-minutes: 15  # Lockout duration
app.security.password-min-length: 8        # Minimum password length
```

### Environment Variables

You can override database credentials using environment variables:

```bash
export DB_USERNAME=myuser
export DB_PASSWORD=mypassword
```

## User Roles

| Role | Permissions |
|------|-------------|
| ADMIN | Full access: manage users, customers, view all audit logs |
| STAFF | Create, read, update, archive customers; view customer audit logs |
| VIEWER | Read-only access to customer list and details |

## Security Features

### Authentication
- Session-based authentication with secure cookies
- BCrypt password hashing with per-user salt
- CSRF protection for all state-changing requests
- Session fixation protection

### Account Lockout
- Account locked after 5 failed login attempts within 15 minutes
- Automatic unlock after lockout duration expires
- Admin can manually unlock accounts

### Audit Trail
All sensitive operations are logged:
- Login success/failure
- Account lockouts
- Customer create/update/archive
- User management operations
- Password resets

## API Endpoints

### Public
- `GET /login` - Login page
- `POST /login` - Process login
- `POST /logout` - Logout

### Customers (Authenticated)
- `GET /customers` - List customers (filterable, paginated)
- `GET /customers/new` - New customer form (ADMIN, STAFF)
- `POST /customers` - Create customer (ADMIN, STAFF)
- `GET /customers/{id}` - View customer details
- `GET /customers/{id}/edit` - Edit form (ADMIN, STAFF)
- `POST /customers/{id}` - Update customer (ADMIN, STAFF)
- `POST /customers/{id}/archive` - Archive customer (ADMIN, STAFF)

### Admin (ADMIN only)
- `GET /admin/users` - List users
- `GET /admin/users/new` - New user form
- `POST /admin/users` - Create user
- `GET /admin/users/{id}/edit` - Edit user form
- `POST /admin/users/{id}` - Update user
- `POST /admin/users/{id}/reset-password` - Reset password
- `POST /admin/users/{id}/unlock` - Unlock account
- `GET /admin/audit` - View audit logs

### User Profile (Authenticated)
- `GET /profile` - View profile
- `GET /profile/change-password` - Change password form
- `POST /profile/change-password` - Update password

## Database Schema

### Users
```sql
CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    lockout_until TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
```

### Customers
```sql
CREATE TABLE customers (
    id UUID PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    status VARCHAR(20) NOT NULL,
    notes TEXT,
    tags VARCHAR(500),
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    archived_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);
```

## Testing

### Run All Tests
```bash
mvn verify
```

### Run Unit Tests Only
```bash
mvn test
```

### Run Integration Tests
```bash
mvn verify -DskipUnitTests
```

### Test Categories
- **Unit Tests**: Service layer tests with Mockito
- **MVC Tests**: Controller tests with MockMvc
- **Integration Tests**: Repository tests with H2
- **Architecture Tests**: ArchUnit rules enforcement

## Quality Gates

The project includes several quality tools:

### Checkstyle
```bash
mvn checkstyle:check
```

### JaCoCo Coverage
```bash
mvn verify
# Report: target/site/jacoco/index.html
```

Coverage thresholds:
- Overall: 70% line coverage
- Service classes: 90% line coverage

## Development

### Code Style
The project uses Checkstyle with custom rules. Key conventions:
- 4-space indentation (no tabs)
- Max line length: 120 characters
- Max method length: 50 lines
- Standard naming conventions

### Adding New Features

1. Create domain entity (if needed)
2. Add Flyway migration
3. Create repository interface
4. Implement service with business logic
5. Add controller with appropriate security
6. Create Thymeleaf templates
7. Write unit and integration tests
8. Update audit logging if needed

## Deployment

### Production Checklist

1. **Change default admin password**
2. **Configure secure database credentials**
3. **Enable HTTPS** (set `server.servlet.session.cookie.secure=true`)
4. **Review logging configuration**
5. **Configure proper session timeout**
6. **Set up database backups**
7. **Configure monitoring (Actuator endpoints)**

### Docker Build (Optional)

```dockerfile
FROM eclipse-temurin:21-jre
COPY target/customer-portal-1.0.0-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

## Threat Model Notes

### Mitigated Threats
- **SQL Injection**: Parameterized queries via JPA
- **XSS**: Thymeleaf auto-escaping
- **CSRF**: Spring Security CSRF tokens
- **Session Hijacking**: Secure cookies, session fixation protection
- **Brute Force**: Account lockout mechanism
- **Password Exposure**: BCrypt hashing, no password logging

### Recommendations for Production
- Use TLS/HTTPS
- Implement rate limiting at load balancer
- Regular security audits
- Monitor audit logs for suspicious activity
- Implement IP allowlisting for admin functions (if applicable)

## Future Improvements

- [ ] Two-factor authentication (2FA)
- [ ] OAuth2/OIDC integration
- [ ] Customer import/export functionality
- [ ] Email notifications (optional external service)
- [ ] Customer activity timeline
- [ ] Dashboard with analytics
- [ ] API versioning for future REST API
- [ ] Internationalization (i18n)

## License

This project is internal software. All rights reserved.
