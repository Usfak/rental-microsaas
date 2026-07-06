# Rental Inventory & Booking SaaS - Complete Implementation Plan

## Executive Summary

This document provides the complete architecture and implementation plan for a **production-grade Rental Inventory & Booking Management SaaS** targeting small event rental companies.

**Core Value Proposition:** Prevent inventory double-booking while being dramatically easier than Excel.

**Tech Stack:**
- **Backend:** Java 21 + Spring Boot 3 + PostgreSQL
- **Frontend:** Next.js 15 + React 19 + TypeScript
- **Billing:** Stripe Subscriptions
- **Deployment:** Docker + Kubernetes

**Timeline:** 12 weeks to production-ready MVP

---

## 📋 Complete Documentation Index

All detailed architecture documents have been created:

1. **[ARCHITECTURE.md](/app/ARCHITECTURE.md)**
   - System architecture diagram
   - Complete folder structure (Backend + Frontend)
   - Database schema with all tables
   - ER diagram
   - Multi-tenancy architecture

2. **[API_DESIGN.md](/app/API_DESIGN.md)**
   - Complete REST API specification
   - All endpoints with request/response examples
   - Error handling standards
   - Authentication flow

3. **[AVAILABILITY_ENGINE.md](/app/AVAILABILITY_ENGINE.md)**
   - Core availability calculation algorithm
   - Concurrency control strategy
   - Date range overlap logic
   - Service implementation details
   - Testing strategy

4. **[ROADMAP.md](/app/ROADMAP.md)**
   - Week-by-week development plan
   - Task breakdown by phase
   - Testing requirements
   - Risk management
   - Success metrics

---

## 🎯 Phase-by-Phase Implementation Plan

### **Phase 1: Foundation** (Weeks 1-2) ✅ START HERE

**Goal:** Get basic infrastructure running

**Backend Setup:**
```bash
# Initialize Spring Boot project
spring init --dependencies=web,data-jpa,postgresql,security,validation rental-backend

# Project structure
rental-backend/
├── src/main/java/com/rentalsaas/
│   ├── RentalApplication.java
│   ├── config/
│   ├── common/
│   ├── auth/
│   ├── organization/
│   └── ...
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

**Frontend Setup:**
```bash
# Initialize Next.js project
npx create-next-app@latest rental-frontend --typescript --tailwind --app

# Install dependencies
cd rental-frontend
npm install @tanstack/react-query axios zod react-hook-form
npx shadcn-ui@latest init

# Project structure
rental-frontend/
├── app/
│   ├── (marketing)/
│   ├── (auth)/
│   └── (dashboard)/
├── components/
├── lib/
└── ...
```

**Docker Compose:**
```yaml
version: '3.8'
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: rental_saas
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: admin123
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  backend:
    build: ./rental-backend
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/rental_saas
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: admin123
    depends_on:
      - postgres
      - redis

  frontend:
    build: ./rental-frontend
    ports:
      - "3000:3000"
    environment:
      NEXT_PUBLIC_API_URL: http://localhost:8080/api/v1
    depends_on:
      - backend

volumes:
  postgres_data:
```

**Week 1 Deliverables:**
- ✅ Docker environment running
- ✅ Database schema created
- ✅ Basic Spring Boot app responding
- ✅ Next.js app rendering

**Week 2 Deliverables:**
- ✅ User registration working
- ✅ Login with JWT working
- ✅ Protected routes functional
- ✅ Organization created on signup

---

### **Phase 2: Inventory** (Weeks 3-4)

**Focus:** Complete inventory management CRUD

**Key Endpoints to Build:**
```
POST   /api/v1/inventory/categories
GET    /api/v1/inventory/categories
POST   /api/v1/inventory/items
GET    /api/v1/inventory/items
PUT    /api/v1/inventory/items/{id}
DELETE /api/v1/inventory/items/{id}
POST   /api/v1/inventory/items/bulk-import
GET    /api/v1/inventory/items/{id}/history
```

**Key UI Pages:**
- `/dashboard/inventory` - Item list with search/filter
- `/dashboard/inventory/new` - Add item form
- `/dashboard/inventory/[id]` - Edit item
- `/dashboard/inventory/categories` - Category management
- `/dashboard/inventory/import` - Bulk import

**Acceptance Criteria:**
- [ ] User can add items with variants
- [ ] User can search and filter items
- [ ] User can bulk import from CSV
- [ ] Inventory history is tracked
- [ ] All CRUD operations work

---

### **Phase 3: Availability Engine** (Weeks 5-6) ⚠️ **MOST CRITICAL**

**This is the heart of the entire system. DO NOT rush this phase.**

**Core Implementation:**

1. **AvailabilityEngine.java**
```java
@Service
public class AvailabilityEngine {
    
    public AvailabilityResponse checkAvailability(AvailabilityRequest request) {
        // 1. Get base item quantities
        // 2. Calculate locked quantities for date range
        // 3. Compute available = base - locked
        // 4. Check if requested <= available
        // 5. Return conflicts if not available
    }
}
```

2. **Pessimistic Locking**
```java
@Transactional
public Booking createBooking(CreateBookingRequest request) {
    // Lock items FOR UPDATE
    List<Item> items = itemRepository.findByIdInForUpdate(request.getItemIds());
    
    // Check availability
    AvailabilityResponse avail = availabilityEngine.checkAvailability(...);
    
    if (!avail.isAvailable()) {
        throw new ConflictException("Items not available");
    }
    
    // Create booking + locks
    // ...
}
```

3. **Testing - MANDATORY**
```java
@Test
void testConcurrentBooking_PreventDoubleBooking() {
    // Simulate 10 users booking same item
    // Only 1 should succeed
    // Verify no double-booking
}
```

**Acceptance Criteria:**
- [ ] Availability calculation is accurate
- [ ] Double-booking is **IMPOSSIBLE**
- [ ] Concurrency test passes (10 concurrent users)
- [ ] Performance < 500ms per check
- [ ] Quote holds expire correctly

**⚠️ DO NOT PROCEED to Phase 4 until this is 100% solid.**

---

### **Phase 4: Booking & Calendar** (Weeks 7-8)

**Focus:** Booking management and calendar UI

**Key Features:**
- Create booking with availability validation
- Booking status transitions
- Interactive calendar with FullCalendar
- Drag & drop rescheduling
- Booking list with filters

**Calendar Integration:**
```tsx
// app/(dashboard)/calendar/page.tsx
import FullCalendar from '@fullcalendar/react'
import dayGridPlugin from '@fullcalendar/daygrid'
import interactionPlugin from '@fullcalendar/interaction'

export default function CalendarPage() {
  return (
    <FullCalendar
      plugins={[dayGridPlugin, interactionPlugin]}
      initialView="dayGridMonth"
      events={bookings}
      editable={true}
      eventDrop={handleReschedule}
    />
  )
}
```

**Acceptance Criteria:**
- [ ] Booking creation validates availability
- [ ] Calendar displays all bookings
- [ ] Drag & drop rescheduling works
- [ ] Status transitions update availability
- [ ] Conflict warnings appear

---

### **Phase 5: Packages, Damage & Reports** (Week 9)

**Quick wins phase - simpler features**

**Package Templates:**
- Pre-configured item bundles
- Quick add to booking/quote
- Example: "Wedding Package" = 100 chairs + 10 tables + 1 tent

**Damage Tracking:**
- Report damaged/lost items
- Auto-update available quantity
- Link to bookings
- Track repair costs

**Reports:**
- Inventory utilization chart
- Most/least used items
- Booking trends over time
- Damage summary
- Export to PDF/CSV

**Acceptance Criteria:**
- [ ] Packages can be created and used
- [ ] Damage reports update inventory
- [ ] Reports show accurate data
- [ ] Export works

---

### **Phase 6: Stripe Billing** (Weeks 10-11)

**Subscription Plans:**
```typescript
const plans = {
  STARTER: {
    price: 19,
    features: ['Up to 500 bookings', 'Basic reports', '1 user']
  },
  PROFESSIONAL: {
    price: 39,
    features: ['Unlimited bookings', 'Advanced reports', '5 users']
  },
  BUSINESS: {
    price: 79,
    features: ['Unlimited everything', 'Priority support', 'API access']
  }
}
```

**Implementation Steps:**

1. **Backend: Stripe Service**
```java
@Service
public class StripeService {
    
    public Subscription createSubscription(String customerId, String priceId) {
        // Create Stripe subscription
        // Set 30-day trial
        // Save to database
    }
    
    public void handleWebhook(String payload, String signature) {
        // Verify signature
        // Handle events
        // Update subscription status
    }
}
```

2. **Frontend: Checkout**
```tsx
import { loadStripe } from '@stripe/stripe-js'

async function handleSubscribe(plan: string) {
  const stripe = await loadStripe(process.env.NEXT_PUBLIC_STRIPE_KEY)
  
  // Create checkout session
  const response = await api.post('/subscriptions/checkout', { plan })
  
  // Redirect to Stripe
  await stripe.redirectToCheckout({ sessionId: response.data.sessionId })
}
```

3. **Webhooks**
```java
@PostMapping("/webhooks/stripe")
public ResponseEntity<Void> handleStripeWebhook(
    @RequestBody String payload,
    @RequestHeader("Stripe-Signature") String signature
) {
    stripeService.handleWebhook(payload, signature);
    return ResponseEntity.ok().build();
}
```

**Acceptance Criteria:**
- [ ] 30-day trial activates on signup
- [ ] Subscription checkout works
- [ ] Webhooks update subscription status
- [ ] Feature gating works by plan
- [ ] Billing portal accessible

---

### **Phase 7: SEO & Marketing** (Week 12)

**Landing Pages:**
- Homepage with hero + features
- Pricing page
- Solution pages (tent rental, wedding rental, etc.)
- About, Contact, Blog

**SEO Optimization:**
```tsx
// app/(marketing)/page.tsx
export const metadata = {
  title: 'Rental Management Software | Never Double-Book Again',
  description: 'Simple rental inventory management for tent, party, and event rentals. 30-day free trial.',
  openGraph: {
    title: 'Rental Management Software',
    description: '...',
    images: ['/og-image.jpg']
  }
}
```

**JSON-LD Structured Data:**
```tsx
<script type="application/ld+json">
{
  "@context": "https://schema.org",
  "@type": "SoftwareApplication",
  "name": "RentalSync",
  "applicationCategory": "BusinessApplication",
  "offers": {
    "@type": "Offer",
    "price": "19.00",
    "priceCurrency": "USD"
  }
}
</script>
```

**Acceptance Criteria:**
- [ ] Lighthouse score > 90
- [ ] All meta tags present
- [ ] Sitemap generated
- [ ] Mobile responsive
- [ ] Fast page loads (< 2s)

---

## 🧪 Testing Strategy

### Backend Testing

**Unit Tests (JUnit 5):**
```java
@Test
void testAvailabilityCalculation_WithConflicts() {
    // Given
    Item item = createItem(totalQty: 10);
    createBooking(item, qty: 8, start: "2025-08-20", end: "2025-08-22");
    
    // When
    AvailabilityResponse response = availabilityEngine.checkAvailability(
        item.getId(), qty: 5, start: "2025-08-21", end: "2025-08-23"
    );
    
    // Then
    assertFalse(response.isAvailable());
    assertEquals(2, response.getAvailableQuantity());
}
```

**Integration Tests (TestContainers):**
```java
@SpringBootTest
@Testcontainers
class BookingIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");
    
    @Test
    void testCreateBooking_Success() {
        // Full integration test with real database
    }
}
```

**Concurrency Tests:**
```java
@Test
void testConcurrentBooking() throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(10);
    CountDownLatch latch = new CountDownLatch(10);
    
    List<Future<Boolean>> futures = new ArrayList<>();
    
    for (int i = 0; i < 10; i++) {
        futures.add(executor.submit(() -> {
            latch.countDown();
            latch.await();
            return bookingService.createBooking(request);
        }));
    }
    
    // Only 1 should succeed if item qty = 1
    long successCount = futures.stream()
        .map(f -> f.get())
        .filter(success -> success)
        .count();
    
    assertEquals(1, successCount);
}
```

### Frontend Testing

**Component Tests (Vitest + React Testing Library):**
```typescript
import { render, screen, fireEvent } from '@testing-library/react'
import { ItemForm } from './ItemForm'

test('validates required fields', async () => {
  render(<ItemForm />)
  
  fireEvent.click(screen.getByText('Save'))
  
  expect(await screen.findByText('Name is required')).toBeInTheDocument()
})
```

**E2E Tests (Playwright):**
```typescript
import { test, expect } from '@playwright/test'

test('user can create booking', async ({ page }) => {
  await page.goto('/login')
  await page.fill('[name="email"]', 'test@example.com')
  await page.fill('[name="password"]', 'password123')
  await page.click('button[type="submit"]')
  
  await page.goto('/dashboard/bookings/new')
  await page.fill('[name="customerName"]', 'John Doe')
  // ... fill form
  await page.click('button[type="submit"]')
  
  await expect(page.getByText('Booking created')).toBeVisible()
})
```

---

## 🚀 Deployment Strategy

### Infrastructure

**Production Stack:**
```
┌─────────────┐
│  CloudFlare │  (CDN + DDoS Protection)
└──────┬──────┘
       │
┌──────▼──────┐
│   AWS ALB   │  (Load Balancer)
└──────┬──────┘
       │
   ┌───▼────────────────┐
   │  Kubernetes (EKS)  │
   │  ┌──────────────┐  │
   │  │  Frontend    │  │  (3 replicas)
   │  │  (Next.js)   │  │
   │  └──────────────┘  │
   │  ┌──────────────┐  │
   │  │  Backend     │  │  (3 replicas)
   │  │  (Spring)    │  │
   │  └──────────────┘  │
   └────────────────────┘
         │
   ┌─────▼──────┐
   │   RDS      │  (PostgreSQL)
   │ (Multi-AZ) │
   └────────────┘
         │
   ┌─────▼──────┐
   │ ElastiCache│  (Redis)
   └────────────┘
```

### CI/CD Pipeline

**GitHub Actions:**
```yaml
name: Deploy

on:
  push:
    branches: [main]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - name: Run tests
        run: mvn test

  build:
    needs: test
    runs-on: ubuntu-latest
    steps:
      - name: Build Docker images
        run: docker build -t rental-backend .
      - name: Push to ECR
        run: docker push ...

  deploy:
    needs: build
    runs-on: ubuntu-latest
    steps:
      - name: Deploy to Kubernetes
        run: kubectl apply -f k8s/
```

### Environment Variables

**Backend (.env):**
```
SPRING_DATASOURCE_URL=jdbc:postgresql://...
SPRING_DATASOURCE_USERNAME=admin
SPRING_DATASOURCE_PASSWORD=***
JWT_SECRET=***
STRIPE_API_KEY=***
STRIPE_WEBHOOK_SECRET=***
AWS_S3_BUCKET=rental-uploads
SMTP_HOST=smtp.sendgrid.net
SMTP_USERNAME=apikey
SMTP_PASSWORD=***
```

**Frontend (.env):**
```
NEXT_PUBLIC_API_URL=https://api.rental-saas.com/api/v1
NEXT_PUBLIC_STRIPE_PUBLISHABLE_KEY=pk_live_***
```

---

## 📊 Monitoring & Alerts

### Application Monitoring

**Metrics to Track:**
1. API response times (p50, p95, p99)
2. Error rates
3. Database query performance
4. Availability check latency
5. Double-booking incidents (MUST BE ZERO)

**Tools:**
- **APM:** New Relic or DataDog
- **Errors:** Sentry
- **Logs:** ELK Stack
- **Uptime:** Pingdom

**Critical Alerts:**
```yaml
Alerts:
  - name: "Double Booking Detected"
    severity: CRITICAL
    condition: double_booking_count > 0
    notify: [email, slack, pagerduty]
  
  - name: "High Availability Check Latency"
    severity: WARNING
    condition: availability_check_p95 > 1000ms
    notify: [slack]
  
  - name: "Stripe Webhook Failures"
    severity: HIGH
    condition: webhook_failure_rate > 5%
    notify: [email, slack]
```

---

## ✅ Definition of Done

### Phase 1 Done When:
- [ ] User can register and login
- [ ] JWT authentication works
- [ ] Organization is created
- [ ] All auth tests pass

### Phase 2 Done When:
- [ ] User can add/edit/delete items
- [ ] Bulk import works
- [ ] Search and filtering work
- [ ] Inventory tests pass

### Phase 3 Done When:
- [ ] Availability checks are accurate
- [ ] Concurrency test passes
- [ ] Zero double-bookings possible
- [ ] Performance < 500ms
- [ ] Load test passes (100 concurrent)

### Phase 4 Done When:
- [ ] Bookings can be created
- [ ] Calendar displays correctly
- [ ] Drag & drop works
- [ ] Status transitions work

### Phase 5 Done When:
- [ ] Packages work
- [ ] Damage tracking works
- [ ] Reports display correctly
- [ ] Export works

### Phase 6 Done When:
- [ ] Stripe checkout works
- [ ] Trial activates automatically
- [ ] Webhooks update status
- [ ] Feature gating works

### Phase 7 Done When:
- [ ] All landing pages published
- [ ] Lighthouse score > 90
- [ ] SEO optimized
- [ ] Mobile responsive

### Production Ready When:
- [ ] All phases complete
- [ ] Security audit passed
- [ ] Load testing passed
- [ ] E2E tests pass
- [ ] Documentation complete
- [ ] Monitoring configured
- [ ] Backups configured
- [ ] No critical bugs

---

## 🎓 Key Learnings & Best Practices

### 1. Availability Engine is Everything
- Spend 2 full weeks on this
- Test extensively for race conditions
- Use pessimistic locking
- Better to reject than double-book

### 2. Don't Skip Testing
- Unit tests catch logic errors
- Integration tests catch DB issues
- Concurrency tests catch race conditions
- E2E tests catch UI bugs

### 3. Security from Day 1
- Never store plain passwords
- Always validate JWT tokens
- Sanitize all inputs
- Use parameterized queries

### 4. Performance Matters
- Index all foreign keys
- Optimize date range queries
- Use connection pooling
- Cache static data

### 5. User Experience Wins
- Fast load times (< 2s)
- Clear error messages
- Intuitive navigation
- Mobile-first design

---

## 📞 Next Steps

**Ready to start? Here's what to do:**

1. **Review all architecture docs:**
   - Read [ARCHITECTURE.md](/app/ARCHITECTURE.md)
   - Read [API_DESIGN.md](/app/API_DESIGN.md)
   - Read [AVAILABILITY_ENGINE.md](/app/AVAILABILITY_ENGINE.md)
   - Read [ROADMAP.md](/app/ROADMAP.md)

2. **Setup development environment:**
   - Install Java 21, Node.js 20, PostgreSQL 16
   - Clone starter projects
   - Run Docker Compose

3. **Start Phase 1:**
   - Follow Week 1 tasks from ROADMAP.md
   - Complete authentication first
   - Don't skip ahead

4. **Stay disciplined:**
   - Complete each phase fully before moving on
   - Don't skip testing
   - Review code daily
   - Track progress against roadmap

**Remember:** Quality over speed. A delayed launch is better than launching with double-booking bugs.

---

## 📚 Additional Resources

- **Spring Boot Docs:** https://spring.io/projects/spring-boot
- **Next.js Docs:** https://nextjs.org/docs
- **Stripe Docs:** https://stripe.com/docs
- **PostgreSQL Docs:** https://www.postgresql.org/docs/
- **FullCalendar Docs:** https://fullcalendar.io/docs

---

**Good luck! Build something incredible! 🚀**
