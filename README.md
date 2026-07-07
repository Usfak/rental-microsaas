# Rental SaaS - Development Environment

## Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 21 (for local development)
- Node.js 20+ (for frontend local development)
- Maven 3.9+ (for backend local development)

### Start All Services

```bash
# Start all services with Docker Compose
docker-compose up -d

# View logs
docker-compose logs -f

# Stop all services
docker-compose down
```

### Services

- **Backend API**: http://localhost:8080
- **Frontend**: http://localhost:3000
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **PostgreSQL**: localhost:5432
  - Database: `rental_saas`
  - Username: `admin`
  - Password: `admin123`

### Local Development (Without Docker)

#### Backend

```bash
cd rental-backend

# Run PostgreSQL with Docker
docker run -d \
  --name rental-postgres \
  -e POSTGRES_DB=rental_saas \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=admin123 \
  -p 5432:5432 \
  postgres:16-alpine

# Run backend
mvn spring-boot:run
```

#### Frontend

```bash
cd rental-frontend

# Install dependencies
npm install

# Run development server
npm run dev
```

## API Documentation

Once the backend is running, visit:
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/api-docs

## Testing the API

### Register a new user

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "organizationName": "ABC Tent Rentals",
    "firstName": "John",
    "lastName": "Doe",
    "email": "john@abcrentals.com",
    "password": "password123",
    "phone": "+1234567890"
  }'
```

### Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@abcrentals.com",
    "password": "password123"
  }'
```

### Get current user (with JWT token)

```bash
curl -X GET http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

## Database Access

```bash
# Connect to PostgreSQL
docker exec -it rental-postgres psql -U admin -d rental_saas

# List tables
\dt

# Query organizations
SELECT * FROM organizations;

# Query users
SELECT * FROM users;
```

## Project Structure

```
.
├── rental-backend/          # Java Spring Boot backend
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/rentalsaas/
│   │   │   │   ├── auth/           # Authentication module
│   │   │   │   ├── organization/   # Organization module
│   │   │   │   ├── common/         # Common utilities
│   │   │   │   └── config/         # Configuration
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── db/migration/   # Flyway migrations
│   │   └── test/
│   ├── Dockerfile
│   └── pom.xml
├── rental-frontend/         # Next.js frontend (to be created)
├── docker-compose.yml
└── README.md
```

## Development Workflow

1. **Phase 1**: Authentication & Foundation ✅ IN PROGRESS
   - [x] Project setup
   - [x] Database schema
   - [x] JWT authentication
   - [x] Register/Login/Logout
   - [ ] Frontend auth pages

2. **Phase 2**: Inventory Management
3. **Phase 3**: Availability Engine
4. **Phase 4**: Booking & Calendar
5. **Phase 5**: Reports & Analytics
6. **Phase 6**: Stripe Billing
7. **Phase 7**: SEO & Marketing

## Troubleshooting

### Backend won't start

```bash
# Check PostgreSQL is running
docker ps | grep postgres

# Check backend logs
docker-compose logs backend

# Rebuild backend
docker-compose up --build backend
```

### Database connection issues

```bash
# Check PostgreSQL health
docker exec rental-postgres pg_isready -U admin

# Reset database
docker-compose down -v
docker-compose up -d postgres
```

## Next Steps

1. Create Next.js frontend
2. Implement login/register UI
3. Build inventory management (Phase 2)
4. Implement availability engine (Phase 3)

## Documentation

See detailed architecture docs:
- [ARCHITECTURE.md](/app/ARCHITECTURE.md)
- [API_DESIGN.md](/app/API_DESIGN.md)
- [AVAILABILITY_ENGINE.md](/app/AVAILABILITY_ENGINE.md)
- [ROADMAP.md](/app/ROADMAP.md)