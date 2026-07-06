# Rental Inventory & Booking SaaS - Complete Architecture

## 1. SYSTEM ARCHITECTURE

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     CLIENT LAYER                            │
├─────────────────────────────────────────────────────────────┤
│  Next.js 15 App Router (React 19)                          │
│  - Marketing Site (SSR/SSG)                                 │
│  - Application Dashboard (CSR with React Query)            │
│  - shadcn/ui + Tailwind CSS                                │
└─────────────────┬───────────────────────────────────────────┘
                  │ HTTPS/REST
                  │
┌─────────────────▼───────────────────────────────────────────┐
│                   API GATEWAY / LOAD BALANCER               │
│                   (Nginx / AWS ALB)                         │
└─────────────────┬───────────────────────────────────────────┘
                  │
┌─────────────────▼───────────────────────────────────────────┐
│              BACKEND LAYER (Spring Boot 3)                  │
├─────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────┐  │
│  │  Presentation Layer (REST Controllers)                │  │
│  └────────────────┬─────────────────────────────────────┘  │
│                   │                                          │
│  ┌────────────────▼─────────────────────────────────────┐  │
│  │  Application Layer (Services, Use Cases)             │  │
│  │  - Authentication Service                             │  │
│  │  - Inventory Service                                  │  │
│  │  - Availability Engine ⚠️ CRITICAL                   │  │
│  │  - Booking Service                                    │  │
│  │  - Billing Service (Stripe)                          │  │
│  └────────────────┬─────────────────────────────────────┘  │
│                   │                                          │
│  ┌────────────────▼─────────────────────────────────────┐  │
│  │  Domain Layer (Entities, Business Logic)             │  │
│  └────────────────┬─────────────────────────────────────┘  │
│                   │                                          │
│  ┌────────────────▼─────────────────────────────────────┐  │
│  │  Infrastructure Layer (Persistence, External APIs)   │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────┬───────────┬──────────────┬───────────────┘
                  │           │              │
        ┌─────────▼──┐  ┌────▼──────┐  ┌───▼──────┐
        │ PostgreSQL │  │   Redis   │  │  Stripe  │
        │  (Primary) │  │  (Cache)  │  │   API    │
        └────────────┘  └───────────┘  └──────────┘
```

### Multi-Tenancy Architecture

**Strategy:** Shared Database, Separate Schema per Organization

```
PostgreSQL Instance
├── public schema (shared auth tables)
├── org_123 schema (Organization 1 data)
├── org_456 schema (Organization 2 data)
└── org_789 schema (Organization 3 data)
```

**Benefits:**
- Strong data isolation
- Per-tenant backups
- Easy tenant migration
- Cost-effective for SMBs

---

## 2. FOLDER STRUCTURE

### Backend Structure (Java Spring Boot)

```
rental-backend/
├── src/
│   ├── main/
│   │   ├── java/com/rentalsaas/
│   │   │   ├── RentalApplication.java
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── JpaConfig.java
│   │   │   │   ├── RedisConfig.java
│   │   │   │   └── StripeConfig.java
│   │   │   ├── common/
│   │   │   │   ├── exception/
│   │   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   │   ├── BusinessException.java
│   │   │   │   │   ├── ResourceNotFoundException.java
│   │   │   │   │   └── ValidationException.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── PageResponse.java
│   │   │   │   │   └── ApiResponse.java
│   │   │   │   └── util/
│   │   │   │       ├── DateUtil.java
│   │   │   │       └── SecurityUtil.java
│   │   │   ├── auth/
│   │   │   │   ├── controller/
│   │   │   │   │   └── AuthController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── AuthService.java
│   │   │   │   │   ├── JwtService.java
│   │   │   │   │   └── UserDetailsServiceImpl.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── LoginRequest.java
│   │   │   │   │   ├── RegisterRequest.java
│   │   │   │   │   ├── TokenResponse.java
│   │   │   │   │   └── UserDTO.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── User.java
│   │   │   │   │   ├── Role.java
│   │   │   │   │   ├── RefreshToken.java
│   │   │   │   │   └── PasswordResetToken.java
│   │   │   │   ├── repository/
│   │   │   │   │   ├── UserRepository.java
│   │   │   │   │   ├── RoleRepository.java
│   │   │   │   │   └── RefreshTokenRepository.java
│   │   │   │   └── mapper/
│   │   │   │       └── UserMapper.java
│   │   │   ├── organization/
│   │   │   │   ├── controller/
│   │   │   │   │   └── OrganizationController.java
│   │   │   │   ├── service/
│   │   │   │   │   └── OrganizationService.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── OrganizationDTO.java
│   │   │   │   │   └── CreateOrganizationRequest.java
│   │   │   │   ├── entity/
│   │   │   │   │   └── Organization.java
│   │   │   │   ├── repository/
│   │   │   │   │   └── OrganizationRepository.java
│   │   │   │   └── mapper/
│   │   │   │       └── OrganizationMapper.java
│   │   │   ├── inventory/
│   │   │   │   ├── controller/
│   │   │   │   │   ├── CategoryController.java
│   │   │   │   │   ├── ItemController.java
│   │   │   │   │   └── InventoryHistoryController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── CategoryService.java
│   │   │   │   │   ├── ItemService.java
│   │   │   │   │   ├── InventoryTransactionService.java
│   │   │   │   │   └── BulkImportService.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── CategoryDTO.java
│   │   │   │   │   ├── ItemDTO.java
│   │   │   │   │   ├── ItemVariantDTO.java
│   │   │   │   │   ├── CreateItemRequest.java
│   │   │   │   │   └── BulkImportRequest.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── Category.java
│   │   │   │   │   ├── Item.java
│   │   │   │   │   ├── ItemVariant.java
│   │   │   │   │   ├── InventoryTransaction.java
│   │   │   │   │   └── ItemStatus.java (enum)
│   │   │   │   ├── repository/
│   │   │   │   │   ├── CategoryRepository.java
│   │   │   │   │   ├── ItemRepository.java
│   │   │   │   │   ├── ItemVariantRepository.java
│   │   │   │   │   └── InventoryTransactionRepository.java
│   │   │   │   └── mapper/
│   │   │   │       ├── CategoryMapper.java
│   │   │   │       └── ItemMapper.java
│   │   │   ├── availability/
│   │   │   │   ├── controller/
│   │   │   │   │   └── AvailabilityController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── AvailabilityEngine.java ⚠️ CRITICAL
│   │   │   │   │   └── AvailabilityLockService.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── AvailabilityRequest.java
│   │   │   │   │   ├── AvailabilityResponse.java
│   │   │   │   │   └── ItemAvailability.java
│   │   │   │   ├── entity/
│   │   │   │   │   └── AvailabilityLock.java
│   │   │   │   └── repository/
│   │   │   │       └── AvailabilityLockRepository.java
│   │   │   ├── booking/
│   │   │   │   ├── controller/
│   │   │   │   │   ├── BookingController.java
│   │   │   │   │   └── QuoteController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── BookingService.java
│   │   │   │   │   ├── QuoteService.java
│   │   │   │   │   └── BookingValidationService.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── BookingDTO.java
│   │   │   │   │   ├── CreateBookingRequest.java
│   │   │   │   │   ├── QuoteDTO.java
│   │   │   │   │   └── CreateQuoteRequest.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── Booking.java
│   │   │   │   │   ├── BookingItem.java
│   │   │   │   │   ├── BookingStatus.java (enum)
│   │   │   │   │   ├── Quote.java
│   │   │   │   │   └── QuoteItem.java
│   │   │   │   ├── repository/
│   │   │   │   │   ├── BookingRepository.java
│   │   │   │   │   ├── BookingItemRepository.java
│   │   │   │   │   └── QuoteRepository.java
│   │   │   │   └── mapper/
│   │   │   │       ├── BookingMapper.java
│   │   │   │       └── QuoteMapper.java
│   │   │   ├── package/
│   │   │   │   ├── controller/
│   │   │   │   │   └── PackageController.java
│   │   │   │   ├── service/
│   │   │   │   │   └── PackageService.java
│   │   │   │   ├── dto/
│   │   │   │   │   └── PackageDTO.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── Package.java
│   │   │   │   │   └── PackageItem.java
│   │   │   │   ├── repository/
│   │   │   │   │   └── PackageRepository.java
│   │   │   │   └── mapper/
│   │   │   │       └── PackageMapper.java
│   │   │   ├── damage/
│   │   │   │   ├── controller/
│   │   │   │   │   └── DamageController.java
│   │   │   │   ├── service/
│   │   │   │   │   └── DamageService.java
│   │   │   │   ├── dto/
│   │   │   │   │   └── DamageReportDTO.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── DamageReport.java
│   │   │   │   │   └── DamageStatus.java (enum)
│   │   │   │   ├── repository/
│   │   │   │   │   └── DamageReportRepository.java
│   │   │   │   └── mapper/
│   │   │   │       └── DamageMapper.java
│   │   │   ├── report/
│   │   │   │   ├── controller/
│   │   │   │   │   └── ReportController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── ReportService.java
│   │   │   │   │   ├── PdfExportService.java
│   │   │   │   │   └── CsvExportService.java
│   │   │   │   └── dto/
│   │   │   │       ├── InventoryUtilizationReport.java
│   │   │   │       ├── BookingTrendReport.java
│   │   │   │       └── DamageReport.java
│   │   │   ├── billing/
│   │   │   │   ├── controller/
│   │   │   │   │   ├── SubscriptionController.java
│   │   │   │   │   └── WebhookController.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── SubscriptionService.java
│   │   │   │   │   ├── StripeService.java
│   │   │   │   │   └── WebhookService.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── SubscriptionDTO.java
│   │   │   │   │   ├── CreateSubscriptionRequest.java
│   │   │   │   │   └── BillingPortalRequest.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── Subscription.java
│   │   │   │   │   ├── SubscriptionPlan.java (enum)
│   │   │   │   │   └── BillingHistory.java
│   │   │   │   ├── repository/
│   │   │   │   │   ├── SubscriptionRepository.java
│   │   │   │   │   └── BillingHistoryRepository.java
│   │   │   │   └── mapper/
│   │   │   │       └── SubscriptionMapper.java
│   │   │   └── notification/
│   │   │       ├── service/
│   │   │       │   ├── EmailService.java
│   │   │       │   └── NotificationService.java
│   │   │       └── dto/
│   │   │           └── EmailDTO.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       └── db/migration/
│   │           ├── V1__create_users_organizations.sql
│   │           ├── V2__create_inventory_tables.sql
│   │           ├── V3__create_booking_tables.sql
│   │           ├── V4__create_subscription_tables.sql
│   │           └── V5__create_indexes.sql
│   └── test/
│       └── java/com/rentalsaas/
│           ├── auth/
│           ├── inventory/
│           ├── availability/
│           ├── booking/
│           └── integration/
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── README.md
```

### Frontend Structure (Next.js)

```
rental-frontend/
├── app/
│   ├── (marketing)/
│   │   ├── page.tsx (Homepage)
│   │   ├── pricing/page.tsx
│   │   ├── features/page.tsx
│   │   ├── about/page.tsx
│   │   ├── contact/page.tsx
│   │   ├── blog/
│   │   │   ├── page.tsx (Blog list)
│   │   │   └── [slug]/page.tsx (Blog post)
│   │   ├── solutions/
│   │   │   ├── tent-rental/page.tsx
│   │   │   ├── wedding-rental/page.tsx
│   │   │   ├── party-rental/page.tsx
│   │   │   └── event-rental/page.tsx
│   │   └── layout.tsx (Marketing layout)
│   ├── (auth)/
│   │   ├── login/page.tsx
│   │   ├── register/page.tsx
│   │   ├── forgot-password/page.tsx
│   │   ├── reset-password/page.tsx
│   │   ├── verify-email/page.tsx
│   │   └── layout.tsx (Auth layout)
│   ├── (dashboard)/
│   │   ├── dashboard/page.tsx (Main dashboard)
│   │   ├── inventory/
│   │   │   ├── page.tsx (Inventory list)
│   │   │   ├── new/page.tsx (Add item)
│   │   │   ├── [id]/page.tsx (Edit item)
│   │   │   ├── categories/page.tsx
│   │   │   ├── import/page.tsx (Bulk import)
│   │   │   └── history/page.tsx
│   │   ├── calendar/
│   │   │   └── page.tsx (Booking calendar)
│   │   ├── bookings/
│   │   │   ├── page.tsx (Bookings list)
│   │   │   ├── new/page.tsx (Create booking)
│   │   │   └── [id]/page.tsx (Booking details)
│   │   ├── quotes/
│   │   │   ├── page.tsx (Quotes list)
│   │   │   ├── new/page.tsx (Create quote)
│   │   │   └── [id]/page.tsx (Quote details)
│   │   ├── packages/
│   │   │   ├── page.tsx (Package templates)
│   │   │   ├── new/page.tsx
│   │   │   └── [id]/page.tsx
│   │   ├── damage/
│   │   │   ├── page.tsx (Damage tracking)
│   │   │   └── new/page.tsx
│   │   ├── reports/
│   │   │   ├── page.tsx (Reports dashboard)
│   │   │   ├── utilization/page.tsx
│   │   │   ├── trends/page.tsx
│   │   │   └── damage/page.tsx
│   │   ├── settings/
│   │   │   ├── page.tsx (Settings overview)
│   │   │   ├── organization/page.tsx
│   │   │   ├── team/page.tsx
│   │   │   ├── subscription/page.tsx
│   │   │   ├── billing/page.tsx
│   │   │   └── notifications/page.tsx
│   │   └── layout.tsx (Dashboard layout)
│   ├── api/ (API routes if needed)
│   │   └── webhooks/
│   │       └── stripe/route.ts
│   ├── layout.tsx (Root layout)
│   ├── globals.css
│   ├── error.tsx
│   ├── loading.tsx
│   └── not-found.tsx
├── components/
│   ├── ui/ (shadcn components)
│   │   ├── button.tsx
│   │   ├── card.tsx
│   │   ├── dialog.tsx
│   │   ├── form.tsx
│   │   ├── input.tsx
│   │   ├── select.tsx
│   │   ├── table.tsx
│   │   ├── calendar.tsx
│   │   └── ... (all shadcn components)
│   ├── features/
│   │   ├── auth/
│   │   │   ├── LoginForm.tsx
│   │   │   ├── RegisterForm.tsx
│   │   │   └── AuthGuard.tsx
│   │   ├── inventory/
│   │   │   ├── ItemForm.tsx
│   │   │   ├── ItemTable.tsx
│   │   │   ├── CategorySelector.tsx
│   │   │   └── BulkImportDialog.tsx
│   │   ├── calendar/
│   │   │   ├── BookingCalendar.tsx
│   │   │   ├── CalendarFilters.tsx
│   │   │   └── DragDropHandler.tsx
│   │   ├── booking/
│   │   │   ├── BookingForm.tsx
│   │   │   ├── AvailabilityChecker.tsx
│   │   │   ├── BookingDetails.tsx
│   │   │   └── BookingList.tsx
│   │   ├── quote/
│   │   │   ├── QuoteForm.tsx
│   │   │   ├── QuoteList.tsx
│   │   │   └── ConvertToBooking.tsx
│   │   ├── package/
│   │   │   ├── PackageForm.tsx
│   │   │   └── PackageSelector.tsx
│   │   ├── damage/
│   │   │   ├── DamageForm.tsx
│   │   │   └── DamageList.tsx
│   │   ├── report/
│   │   │   ├── UtilizationChart.tsx
│   │   │   ├── TrendChart.tsx
│   │   │   └── ExportButton.tsx
│   │   └── subscription/
│   │       ├── PlanSelector.tsx
│   │       ├── SubscriptionCard.tsx
│   │       └── BillingPortal.tsx
│   ├── layout/
│   │   ├── Header.tsx
│   │   ├── Sidebar.tsx
│   │   ├── Footer.tsx
│   │   ├── Navbar.tsx (Marketing)
│   │   └── DashboardNav.tsx
│   └── shared/
│       ├── LoadingSpinner.tsx
│       ├── EmptyState.tsx
│       ├── ConfirmDialog.tsx
│       └── ErrorBoundary.tsx
├── lib/
│   ├── api/
│   │   ├── client.ts (Axios config)
│   │   ├── auth.ts
│   │   ├── inventory.ts
│   │   ├── booking.ts
│   │   ├── quote.ts
│   │   ├── report.ts
│   │   └── subscription.ts
│   ├── hooks/
│   │   ├── useAuth.ts
│   │   ├── useInventory.ts
│   │   ├── useBooking.ts
│   │   ├── useAvailability.ts
│   │   └── useSubscription.ts
│   ├── utils/
│   │   ├── cn.ts (classnames)
│   │   ├── date.ts
│   │   ├── format.ts
│   │   └── validation.ts
│   ├── stores/
│   │   ├── authStore.ts
│   │   └── uiStore.ts
│   ├── schemas/
│   │   ├── auth.ts (Zod schemas)
│   │   ├── inventory.ts
│   │   ├── booking.ts
│   │   └── quote.ts
│   └── constants/
│       ├── routes.ts
│       ├── testIds.ts
│       └── config.ts
├── public/
│   ├── images/
│   ├── icons/
│   └── robots.txt
├── .env.local
├── .env.production
├── next.config.js
├── tsconfig.json
├── tailwind.config.ts
├── postcss.config.js
├── package.json
├── Dockerfile
└── README.md
```

---

## 3. DATABASE SCHEMA (PostgreSQL)

### Schema Design Principles

1. **Multi-Tenancy:** organization_id in every table
2. **Soft Deletes:** deleted_at timestamp
3. **Audit Trail:** created_at, updated_at, created_by, updated_by
4. **UUID Primary Keys:** Better for distributed systems
5. **Proper Indexes:** On frequently queried columns
6. **Foreign Keys:** Ensure referential integrity
7. **Check Constraints:** Data validation at DB level

### Core Tables

```sql
-- =====================================================
-- AUTHENTICATION & ORGANIZATION TABLES
-- =====================================================

CREATE TABLE organizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(100) UNIQUE NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(50),
    address TEXT,
    city VARCHAR(100),
    state VARCHAR(100),
    postal_code VARCHAR(20),
    country VARCHAR(100),
    timezone VARCHAR(50) DEFAULT 'America/New_York',
    currency VARCHAR(3) DEFAULT 'USD',
    is_active BOOLEAN DEFAULT TRUE,
    trial_ends_at TIMESTAMP,
    onboarded_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(50),
    role VARCHAR(50) NOT NULL, -- OWNER, ADMIN, STAFF
    is_active BOOLEAN DEFAULT TRUE,
    email_verified BOOLEAN DEFAULT FALSE,
    email_verified_at TIMESTAMP,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP,
    CONSTRAINT users_role_check CHECK (role IN ('OWNER', 'ADMIN', 'STAFF'))
);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(500) UNIQUE NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP
);

CREATE TABLE password_reset_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(500) UNIQUE NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- SUBSCRIPTION & BILLING TABLES
-- =====================================================

CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID UNIQUE NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    stripe_customer_id VARCHAR(255) UNIQUE,
    stripe_subscription_id VARCHAR(255) UNIQUE,
    plan VARCHAR(50) NOT NULL, -- STARTER, PROFESSIONAL, BUSINESS
    status VARCHAR(50) NOT NULL, -- ACTIVE, TRIALING, PAST_DUE, CANCELED, PAUSED
    billing_cycle VARCHAR(20) DEFAULT 'MONTHLY', -- MONTHLY, ANNUAL
    current_period_start TIMESTAMP,
    current_period_end TIMESTAMP,
    trial_start TIMESTAMP,
    trial_end TIMESTAMP,
    cancel_at TIMESTAMP,
    canceled_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT subscriptions_plan_check CHECK (plan IN ('STARTER', 'PROFESSIONAL', 'BUSINESS')),
    CONSTRAINT subscriptions_status_check CHECK (status IN ('ACTIVE', 'TRIALING', 'PAST_DUE', 'CANCELED', 'PAUSED'))
);

CREATE TABLE billing_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    subscription_id UUID REFERENCES subscriptions(id),
    stripe_invoice_id VARCHAR(255),
    stripe_payment_intent_id VARCHAR(255),
    amount DECIMAL(10, 2) NOT NULL,
    currency VARCHAR(3) DEFAULT 'USD',
    status VARCHAR(50), -- PAID, UNPAID, VOID, DRAFT
    invoice_pdf_url TEXT,
    period_start TIMESTAMP,
    period_end TIMESTAMP,
    paid_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- INVENTORY TABLES
-- =====================================================

CREATE TABLE categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parent_category_id UUID REFERENCES categories(id),
    sort_order INT DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    deleted_at TIMESTAMP,
    UNIQUE(organization_id, name)
);

CREATE TABLE items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    category_id UUID REFERENCES categories(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    sku VARCHAR(100),
    total_quantity INT NOT NULL DEFAULT 0,
    available_quantity INT NOT NULL DEFAULT 0,
    damaged_quantity INT DEFAULT 0,
    lost_quantity INT DEFAULT 0,
    under_repair_quantity INT DEFAULT 0,
    unit_price DECIMAL(10, 2),
    replacement_cost DECIMAL(10, 2),
    is_active BOOLEAN DEFAULT TRUE,
    image_url TEXT,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    deleted_at TIMESTAMP,
    CONSTRAINT items_quantity_check CHECK (
        total_quantity = available_quantity + damaged_quantity + lost_quantity + under_repair_quantity
    ),
    UNIQUE(organization_id, sku)
);

CREATE TABLE item_variants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    variant_name VARCHAR(255) NOT NULL, -- e.g., "Large", "Red", "60 inch"
    variant_type VARCHAR(50), -- SIZE, COLOR, DIMENSION
    sku VARCHAR(100),
    quantity INT NOT NULL DEFAULT 0,
    price_adjustment DECIMAL(10, 2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(item_id, variant_name)
);

CREATE TABLE inventory_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    transaction_type VARCHAR(50) NOT NULL, -- ADDED, REMOVED, DAMAGED, LOST, REPAIRED, ADJUSTED
    quantity INT NOT NULL,
    previous_quantity INT,
    new_quantity INT,
    reason TEXT,
    reference_type VARCHAR(50), -- BOOKING, DAMAGE_REPORT, MANUAL
    reference_id UUID,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    CONSTRAINT inventory_transactions_type_check CHECK (
        transaction_type IN ('ADDED', 'REMOVED', 'DAMAGED', 'LOST', 'REPAIRED', 'ADJUSTED')
    )
);

-- =====================================================
-- BOOKING TABLES
-- =====================================================

CREATE TABLE bookings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    booking_number VARCHAR(50) UNIQUE NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_email VARCHAR(255),
    customer_phone VARCHAR(50),
    event_name VARCHAR(255),
    event_type VARCHAR(100), -- Wedding, Birthday, Corporate, etc.
    delivery_date DATE NOT NULL,
    event_date DATE NOT NULL,
    pickup_date DATE NOT NULL,
    delivery_address TEXT,
    delivery_city VARCHAR(100),
    delivery_state VARCHAR(100),
    delivery_postal_code VARCHAR(20),
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT', -- DRAFT, CONFIRMED, DELIVERED, IN_USE, PICKED_UP, COMPLETED, CANCELED
    total_amount DECIMAL(10, 2),
    deposit_amount DECIMAL(10, 2),
    balance_amount DECIMAL(10, 2),
    payment_status VARCHAR(50) DEFAULT 'PENDING', -- PENDING, PARTIAL, PAID
    notes TEXT,
    internal_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    deleted_at TIMESTAMP,
    CONSTRAINT bookings_status_check CHECK (
        status IN ('DRAFT', 'CONFIRMED', 'DELIVERED', 'IN_USE', 'PICKED_UP', 'COMPLETED', 'CANCELED')
    ),
    CONSTRAINT bookings_date_check CHECK (delivery_date <= event_date AND event_date <= pickup_date)
);

CREATE TABLE booking_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2),
    total_price DECIMAL(10, 2),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT booking_items_quantity_check CHECK (quantity > 0)
);

CREATE TABLE quotes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    quote_number VARCHAR(50) UNIQUE NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_email VARCHAR(255),
    customer_phone VARCHAR(50),
    event_name VARCHAR(255),
    event_date DATE,
    delivery_date DATE,
    pickup_date DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT', -- DRAFT, SENT, ACCEPTED, REJECTED, EXPIRED, CONVERTED
    total_amount DECIMAL(10, 2),
    valid_until DATE,
    converted_to_booking_id UUID REFERENCES bookings(id),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    deleted_at TIMESTAMP,
    CONSTRAINT quotes_status_check CHECK (
        status IN ('DRAFT', 'SENT', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CONVERTED')
    )
);

CREATE TABLE quote_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL REFERENCES quotes(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2),
    total_price DECIMAL(10, 2),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- PACKAGE TEMPLATES
-- =====================================================

CREATE TABLE packages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    total_price DECIMAL(10, 2),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    deleted_at TIMESTAMP,
    UNIQUE(organization_id, name)
);

CREATE TABLE package_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    package_id UUID NOT NULL REFERENCES packages(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    quantity INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT package_items_quantity_check CHECK (quantity > 0)
);

-- =====================================================
-- DAMAGE TRACKING
-- =====================================================

CREATE TABLE damage_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    booking_id UUID REFERENCES bookings(id),
    damage_type VARCHAR(50) NOT NULL, -- DAMAGED, LOST, STOLEN
    quantity INT NOT NULL,
    damage_description TEXT,
    repair_cost DECIMAL(10, 2),
    replacement_cost DECIMAL(10, 2),
    status VARCHAR(50) DEFAULT 'REPORTED', -- REPORTED, UNDER_REPAIR, REPAIRED, WRITTEN_OFF
    reported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    repaired_at TIMESTAMP,
    reported_by UUID REFERENCES users(id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT damage_reports_type_check CHECK (damage_type IN ('DAMAGED', 'LOST', 'STOLEN')),
    CONSTRAINT damage_reports_status_check CHECK (
        status IN ('REPORTED', 'UNDER_REPAIR', 'REPAIRED', 'WRITTEN_OFF')
    )
);

-- =====================================================
-- AVAILABILITY LOCKING (Prevent Double Booking)
-- =====================================================

CREATE TABLE availability_locks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    booking_id UUID REFERENCES bookings(id),
    quote_id UUID REFERENCES quotes(id),
    lock_type VARCHAR(50) NOT NULL, -- BOOKING, QUOTE_HOLD
    quantity INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    expires_at TIMESTAMP, -- For quote holds
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT availability_locks_type_check CHECK (lock_type IN ('BOOKING', 'QUOTE_HOLD')),
    CONSTRAINT availability_locks_date_check CHECK (start_date <= end_date)
);

-- =====================================================
-- INDEXES FOR PERFORMANCE
-- =====================================================

-- Users
CREATE INDEX idx_users_organization_id ON users(organization_id);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);

-- Subscriptions
CREATE INDEX idx_subscriptions_organization_id ON subscriptions(organization_id);
CREATE INDEX idx_subscriptions_status ON subscriptions(status);
CREATE INDEX idx_subscriptions_trial_end ON subscriptions(trial_end);

-- Items
CREATE INDEX idx_items_organization_id ON items(organization_id);
CREATE INDEX idx_items_category_id ON items(category_id);
CREATE INDEX idx_items_sku ON items(sku);
CREATE INDEX idx_items_is_active ON items(is_active);

-- Bookings
CREATE INDEX idx_bookings_organization_id ON bookings(organization_id);
CREATE INDEX idx_bookings_status ON bookings(status);
CREATE INDEX idx_bookings_delivery_date ON bookings(delivery_date);
CREATE INDEX idx_bookings_event_date ON bookings(event_date);
CREATE INDEX idx_bookings_pickup_date ON bookings(pickup_date);
CREATE INDEX idx_bookings_created_at ON bookings(created_at DESC);

-- Quotes
CREATE INDEX idx_quotes_organization_id ON quotes(organization_id);
CREATE INDEX idx_quotes_status ON quotes(status);
CREATE INDEX idx_quotes_valid_until ON quotes(valid_until);

-- Availability Locks (CRITICAL FOR PERFORMANCE)
CREATE INDEX idx_availability_locks_organization_id ON availability_locks(organization_id);
CREATE INDEX idx_availability_locks_item_id ON availability_locks(item_id);
CREATE INDEX idx_availability_locks_dates ON availability_locks(start_date, end_date);
CREATE INDEX idx_availability_locks_booking_id ON availability_locks(booking_id);
CREATE INDEX idx_availability_locks_expires_at ON availability_locks(expires_at);

-- Inventory Transactions
CREATE INDEX idx_inventory_transactions_organization_id ON inventory_transactions(organization_id);
CREATE INDEX idx_inventory_transactions_item_id ON inventory_transactions(item_id);
CREATE INDEX idx_inventory_transactions_created_at ON inventory_transactions(created_at DESC);

-- Damage Reports
CREATE INDEX idx_damage_reports_organization_id ON damage_reports(organization_id);
CREATE INDEX idx_damage_reports_item_id ON damage_reports(item_id);
CREATE INDEX idx_damage_reports_status ON damage_reports(status);
```

---

## 4. ER DIAGRAM

```
┌─────────────────────┐
│   ORGANIZATIONS     │
│─────────────────────│
│ id (PK)            │
│ name               │
│ trial_ends_at      │◄──────────┐
└──────────┬──────────┘           │
           │                      │
           │ 1:N                  │
           │                      │
┌──────────▼──────────┐           │
│       USERS         │           │
│─────────────────────│           │ 1:1
│ id (PK)            │           │
│ organization_id(FK)│           │
│ email              │           │
│ role               │           │
└──────────┬──────────┘   ┌───────▼───────┐
           │              │ SUBSCRIPTIONS │
           │ 1:N          │───────────────│
           │              │ id (PK)       │
┌──────────▼──────────┐   │ org_id (FK)   │
│   REFRESH_TOKENS    │   │ stripe_sub_id │
│─────────────────────│   │ plan          │
│ id (PK)            │   │ status        │
│ user_id (FK)       │   └───────────────┘
│ token              │
└─────────────────────┘
                                 
┌─────────────────────┐
│    CATEGORIES       │
│─────────────────────│
│ id (PK)            │
│ organization_id(FK)│◄─────────┐
│ name               │          │
└──────────┬──────────┘          │
           │                     │
           │ 1:N                 │
           │                     │
┌──────────▼──────────┐          │
│       ITEMS         │          │
│─────────────────────│          │
│ id (PK)            │          │ N:1
│ organization_id(FK)├──────────┘
│ category_id (FK)   │
│ total_quantity     │
│ available_quantity │
└──────────┬──────────┘
           │
           │ 1:N
           │
┌──────────▼──────────────┐
│   ITEM_VARIANTS         │
│─────────────────────────│
│ id (PK)                │
│ item_id (FK)           │
│ variant_name           │
│ quantity               │
└─────────────────────────┘
           
           
┌──────────────────────┐
│      BOOKINGS        │
│──────────────────────│
│ id (PK)             │
│ organization_id (FK)│
│ booking_number      │
│ customer_name       │
│ delivery_date       │
│ event_date          │
│ pickup_date         │
│ status              │
└───────────┬──────────┘
            │
            │ 1:N
            │
┌───────────▼──────────┐
│   BOOKING_ITEMS      │
│──────────────────────│
│ id (PK)             │
│ booking_id (FK)     │
│ item_id (FK)        │
│ quantity            │
│ unit_price          │
└──────────────────────┘


┌──────────────────────┐
│       QUOTES         │
│──────────────────────│
│ id (PK)             │
│ organization_id (FK)│
│ quote_number        │
│ status              │
│ valid_until         │
│ converted_booking_id│──┐
└───────────┬──────────┘  │
            │             │ 1:1
            │ 1:N         │
            │             │
┌───────────▼──────────┐  │
│    QUOTE_ITEMS       │  │
│──────────────────────│  │
│ id (PK)             │  │
│ quote_id (FK)       │  │
│ item_id (FK)        │  │
│ quantity            │  │
└──────────────────────┘  │
                          │
            ┌─────────────┘
            │
            ▼
    (References BOOKINGS)


┌──────────────────────┐
│      PACKAGES        │
│──────────────────────│
│ id (PK)             │
│ organization_id (FK)│
│ name                │
│ total_price         │
└───────────┬──────────┘
            │
            │ 1:N
            │
┌───────────▼──────────┐
│   PACKAGE_ITEMS      │
│──────────────────────│
│ id (PK)             │
│ package_id (FK)     │
│ item_id (FK)        │
│ quantity            │
└──────────────────────┘


┌──────────────────────┐
│   DAMAGE_REPORTS     │
│──────────────────────│
│ id (PK)             │
│ organization_id (FK)│
│ item_id (FK)        │
│ booking_id (FK)     │
│ damage_type         │
│ quantity            │
│ status              │
└──────────────────────┘


┌─────────────────────────┐
│  AVAILABILITY_LOCKS     │
│─────────────────────────│
│ id (PK)                │
│ organization_id (FK)   │
│ item_id (FK)           │
│ booking_id (FK)        │
│ quote_id (FK)          │
│ lock_type              │
│ quantity               │
│ start_date             │
│ end_date               │
│ expires_at             │
└─────────────────────────┘
```

**Key Relationships:**
- Organizations has one-to-many Users
- Organizations has one-to-one Subscription
- Items belong to Categories
- Bookings have many BookingItems (Many-to-Many with Items)
- Quotes have many QuoteItems (Many-to-Many with Items)
- Packages have many PackageItems (Many-to-Many with Items)
- Quotes can be converted to Bookings (one-to-one)
- AvailabilityLocks prevent double-booking by tracking reserved inventory

