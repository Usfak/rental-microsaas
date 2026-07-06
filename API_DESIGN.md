# API Design & REST Endpoints

## API Standards

- **Base URL:** `https://api.rental-saas.com/api/v1`
- **Authentication:** Bearer JWT Token
- **Content-Type:** application/json
- **Rate Limiting:** 100 requests/minute per organization
- **Pagination:** Cursor-based or offset-based
- **Date Format:** ISO 8601 (YYYY-MM-DD)
- **Error Format:** RFC 7807 (Problem Details)

---

## Common Response Formats

### Success Response
```json
{
  "success": true,
  "data": { ... },
  "message": "Operation successful"
}
```

### Paginated Response
```json
{
  "success": true,
  "data": [...],
  "pagination": {
    "page": 1,
    "pageSize": 20,
    "totalPages": 5,
    "totalElements": 95,
    "hasNext": true,
    "hasPrevious": false
  }
}
```

### Error Response
```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request data",
    "details": [
      {
        "field": "email",
        "message": "Email is required"
      }
    ]
  },
  "timestamp": "2025-08-15T10:30:00Z"
}
```

---

## 1. AUTHENTICATION ENDPOINTS

### POST /auth/register
Register new user and organization

**Request:**
```json
{
  "organizationName": "ABC Tent Rentals",
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@abcrentals.com",
  "password": "SecurePass123!",
  "phone": "+1234567890"
}
```

**Response:** 201 Created
```json
{
  "success": true,
  "data": {
    "user": {
      "id": "uuid",
      "firstName": "John",
      "lastName": "Doe",
      "email": "john@abcrentals.com",
      "role": "OWNER"
    },
    "organization": {
      "id": "uuid",
      "name": "ABC Tent Rentals",
      "slug": "abc-tent-rentals",
      "trialEndsAt": "2025-09-14T10:30:00Z"
    },
    "accessToken": "jwt_token",
    "refreshToken": "refresh_token",
    "expiresIn": 3600
  },
  "message": "Registration successful. Please verify your email."
}
```

---

### POST /auth/login
Authenticate user

**Request:**
```json
{
  "email": "john@abcrentals.com",
  "password": "SecurePass123!"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "user": {
      "id": "uuid",
      "firstName": "John",
      "lastName": "Doe",
      "email": "john@abcrentals.com",
      "role": "OWNER",
      "organization": {
        "id": "uuid",
        "name": "ABC Tent Rentals"
      }
    },
    "accessToken": "jwt_token",
    "refreshToken": "refresh_token",
    "expiresIn": 3600
  }
}
```

---

### POST /auth/refresh
Refresh access token

**Request:**
```json
{
  "refreshToken": "refresh_token"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "accessToken": "new_jwt_token",
    "refreshToken": "new_refresh_token",
    "expiresIn": 3600
  }
}
```

---

### POST /auth/logout
Logout user (revoke refresh token)

**Headers:** `Authorization: Bearer {token}`

**Response:** 200 OK
```json
{
  "success": true,
  "message": "Logged out successfully"
}
```

---

### POST /auth/forgot-password
Request password reset

**Request:**
```json
{
  "email": "john@abcrentals.com"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "message": "Password reset email sent"
}
```

---

### POST /auth/reset-password
Reset password with token

**Request:**
```json
{
  "token": "reset_token",
  "newPassword": "NewSecurePass123!"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "message": "Password reset successful"
}
```

---

### POST /auth/verify-email
Verify email with token

**Request:**
```json
{
  "token": "verification_token"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "message": "Email verified successfully"
}
```

---

## 2. INVENTORY ENDPOINTS

### GET /inventory/categories
Get all categories

**Query Params:**
- `page` (default: 0)
- `size` (default: 20)
- `sort` (default: name,asc)

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "name": "Tents",
      "description": "Various tent types",
      "isActive": true,
      "itemCount": 25,
      "createdAt": "2025-01-01T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

---

### POST /inventory/categories
Create category

**Request:**
```json
{
  "name": "Tents",
  "description": "Various tent types",
  "parentCategoryId": null
}
```

**Response:** 201 Created

---

### GET /inventory/items
Get all inventory items

**Query Params:**
- `page` (default: 0)
- `size` (default: 20)
- `categoryId` (optional)
- `search` (optional)
- `isActive` (optional)
- `sort` (default: name,asc)

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "name": "20x20 White Tent",
      "sku": "TENT-20X20-WHT",
      "category": {
        "id": "uuid",
        "name": "Tents"
      },
      "totalQuantity": 10,
      "availableQuantity": 7,
      "damagedQuantity": 1,
      "lostQuantity": 0,
      "underRepairQuantity": 2,
      "unitPrice": 250.00,
      "replacementCost": 1500.00,
      "isActive": true,
      "imageUrl": "https://...",
      "variants": [
        {
          "id": "uuid",
          "variantName": "With Sides",
          "quantity": 5
        }
      ],
      "createdAt": "2025-01-15T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

---

### POST /inventory/items
Create inventory item

**Request:**
```json
{
  "categoryId": "uuid",
  "name": "20x20 White Tent",
  "description": "Large white event tent",
  "sku": "TENT-20X20-WHT",
  "totalQuantity": 10,
  "unitPrice": 250.00,
  "replacementCost": 1500.00,
  "imageUrl": "https://...",
  "variants": [
    {
      "variantName": "With Sides",
      "variantType": "OPTION",
      "quantity": 5,
      "priceAdjustment": 50.00
    }
  ]
}
```

**Response:** 201 Created

---

### GET /inventory/items/{id}
Get item by ID

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "name": "20x20 White Tent",
    "sku": "TENT-20X20-WHT",
    "category": { ... },
    "totalQuantity": 10,
    "availableQuantity": 7,
    "damagedQuantity": 1,
    "unitPrice": 250.00,
    "variants": [ ... ],
    "history": [
      {
        "id": "uuid",
        "transactionType": "ADDED",
        "quantity": 10,
        "reason": "Initial stock",
        "createdAt": "2025-01-15T10:00:00Z",
        "createdBy": {
          "name": "John Doe"
        }
      }
    ]
  }
}
```

---

### PUT /inventory/items/{id}
Update item

**Request:** (Same as POST, all fields optional)

**Response:** 200 OK

---

### DELETE /inventory/items/{id}
Soft delete item

**Response:** 204 No Content

---

### POST /inventory/items/bulk-import
Bulk import items from CSV

**Request:** (multipart/form-data)
```
file: items.csv
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "imported": 45,
    "failed": 2,
    "errors": [
      {
        "row": 3,
        "error": "Duplicate SKU"
      }
    ]
  }
}
```

---

### GET /inventory/items/{id}/history
Get item transaction history

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "transactionType": "REMOVED",
      "quantity": -3,
      "previousQuantity": 10,
      "newQuantity": 7,
      "reason": "Booked for event",
      "referenceType": "BOOKING",
      "referenceId": "booking_uuid",
      "createdAt": "2025-08-01T10:00:00Z",
      "createdBy": {
        "name": "Jane Smith"
      }
    }
  ]
}
```

---

## 3. AVAILABILITY ENDPOINTS

### POST /availability/check
Check item availability for date range ⚠️ CRITICAL

**Request:**
```json
{
  "items": [
    {
      "itemId": "uuid",
      "variantId": "uuid",
      "quantity": 5
    },
    {
      "itemId": "uuid",
      "quantity": 10
    }
  ],
  "startDate": "2025-08-20",
  "endDate": "2025-08-22",
  "excludeBookingId": "uuid" // Optional, for editing existing booking
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "available": true,
    "items": [
      {
        "itemId": "uuid",
        "itemName": "20x20 White Tent",
        "variantId": "uuid",
        "variantName": "With Sides",
        "requestedQuantity": 5,
        "availableQuantity": 7,
        "isAvailable": true,
        "conflicts": []
      },
      {
        "itemId": "uuid",
        "itemName": "Folding Chair",
        "requestedQuantity": 10,
        "availableQuantity": 8,
        "isAvailable": false,
        "conflicts": [
          {
            "bookingId": "uuid",
            "bookingNumber": "BK-2025-001",
            "customerName": "Smith Wedding",
            "startDate": "2025-08-20",
            "endDate": "2025-08-21",
            "lockedQuantity": 50
          }
        ]
      }
    ]
  }
}
```

---

### POST /availability/lock
Create temporary availability lock (for quotes)

**Request:**
```json
{
  "quoteId": "uuid",
  "items": [
    {
      "itemId": "uuid",
      "quantity": 5
    }
  ],
  "startDate": "2025-08-20",
  "endDate": "2025-08-22",
  "expiresAt": "2025-08-15T23:59:59Z"
}
```

**Response:** 201 Created

---

### DELETE /availability/lock/{lockId}
Release availability lock

**Response:** 204 No Content

---

## 4. BOOKING ENDPOINTS

### GET /bookings
Get all bookings

**Query Params:**
- `page` (default: 0)
- `size` (default: 20)
- `status` (optional: DRAFT, CONFIRMED, etc.)
- `startDate` (optional)
- `endDate` (optional)
- `search` (optional: customer name or booking number)
- `sort` (default: createdAt,desc)

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "bookingNumber": "BK-2025-001",
      "customerName": "John Smith",
      "customerEmail": "john.smith@email.com",
      "customerPhone": "+1234567890",
      "eventName": "Smith Wedding",
      "eventType": "Wedding",
      "deliveryDate": "2025-08-20",
      "eventDate": "2025-08-21",
      "pickupDate": "2025-08-22",
      "status": "CONFIRMED",
      "totalAmount": 1250.00,
      "depositAmount": 500.00,
      "balanceAmount": 750.00,
      "paymentStatus": "PARTIAL",
      "itemCount": 3,
      "createdAt": "2025-07-01T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

---

### POST /bookings
Create booking

**Request:**
```json
{
  "customerName": "John Smith",
  "customerEmail": "john.smith@email.com",
  "customerPhone": "+1234567890",
  "eventName": "Smith Wedding",
  "eventType": "Wedding",
  "deliveryDate": "2025-08-20",
  "eventDate": "2025-08-21",
  "pickupDate": "2025-08-22",
  "deliveryAddress": "123 Main St",
  "deliveryCity": "New York",
  "deliveryState": "NY",
  "deliveryPostalCode": "10001",
  "items": [
    {
      "itemId": "uuid",
      "variantId": "uuid",
      "quantity": 1,
      "unitPrice": 250.00
    },
    {
      "itemId": "uuid",
      "quantity": 50,
      "unitPrice": 5.00
    }
  ],
  "totalAmount": 1250.00,
  "depositAmount": 500.00,
  "notes": "Delivery after 2pm",
  "internalNotes": "VIP customer"
}
```

**Response:** 201 Created
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "bookingNumber": "BK-2025-001",
    "status": "DRAFT",
    ...
  },
  "message": "Booking created successfully"
}
```

**Errors:**
- 409 Conflict: Items not available for selected dates

---

### GET /bookings/{id}
Get booking by ID

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "bookingNumber": "BK-2025-001",
    "customerName": "John Smith",
    "customerEmail": "john.smith@email.com",
    "customerPhone": "+1234567890",
    "eventName": "Smith Wedding",
    "eventType": "Wedding",
    "deliveryDate": "2025-08-20",
    "eventDate": "2025-08-21",
    "pickupDate": "2025-08-22",
    "deliveryAddress": "123 Main St, New York, NY 10001",
    "status": "CONFIRMED",
    "totalAmount": 1250.00,
    "depositAmount": 500.00,
    "balanceAmount": 750.00,
    "paymentStatus": "PARTIAL",
    "notes": "Delivery after 2pm",
    "internalNotes": "VIP customer",
    "items": [
      {
        "id": "uuid",
        "item": {
          "id": "uuid",
          "name": "20x20 White Tent",
          "sku": "TENT-20X20-WHT",
          "imageUrl": "https://..."
        },
        "variant": {
          "id": "uuid",
          "variantName": "With Sides"
        },
        "quantity": 1,
        "unitPrice": 250.00,
        "totalPrice": 250.00
      }
    ],
    "createdAt": "2025-07-01T10:00:00Z",
    "createdBy": {
      "name": "Jane Doe"
    },
    "updatedAt": "2025-07-05T14:30:00Z"
  }
}
```

---

### PUT /bookings/{id}
Update booking

**Request:** (Same as POST, all fields optional)

**Response:** 200 OK

---

### PATCH /bookings/{id}/status
Update booking status

**Request:**
```json
{
  "status": "CONFIRMED"
}
```

**Response:** 200 OK

---

### DELETE /bookings/{id}
Cancel booking (soft delete)

**Response:** 204 No Content

---

### GET /bookings/calendar
Get bookings for calendar view

**Query Params:**
- `startDate` (required)
- `endDate` (required)
- `view` (optional: day, week, month)

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "title": "Smith Wedding - BK-2025-001",
      "start": "2025-08-20",
      "end": "2025-08-22",
      "status": "CONFIRMED",
      "customerName": "John Smith",
      "eventName": "Smith Wedding",
      "color": "#10b981"
    }
  ]
}
```

---

## 5. QUOTE ENDPOINTS

### GET /quotes
Get all quotes

**Query Params:**
- `page`, `size`, `status`, `search`, `sort`

**Response:** 200 OK (Similar to bookings)

---

### POST /quotes
Create quote

**Request:** (Similar to booking creation)

**Response:** 201 Created

---

### GET /quotes/{id}
Get quote by ID

**Response:** 200 OK (Similar to booking details)

---

### PUT /quotes/{id}
Update quote

**Response:** 200 OK

---

### POST /quotes/{id}/convert
Convert quote to booking

**Request:**
```json
{
  "deliveryDate": "2025-08-20",
  "eventDate": "2025-08-21",
  "pickupDate": "2025-08-22",
  "depositAmount": 500.00
}
```

**Response:** 201 Created
```json
{
  "success": true,
  "data": {
    "booking": { ... },
    "quote": {
      "id": "uuid",
      "status": "CONVERTED"
    }
  },
  "message": "Quote converted to booking successfully"
}
```

---

### PATCH /quotes/{id}/status
Update quote status

**Request:**
```json
{
  "status": "SENT"
}
```

**Response:** 200 OK

---

## 6. PACKAGE ENDPOINTS

### GET /packages
Get all package templates

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "name": "Wedding Package - Small",
      "description": "Perfect for weddings up to 100 guests",
      "totalPrice": 2500.00,
      "isActive": true,
      "items": [
        {
          "item": {
            "id": "uuid",
            "name": "20x20 White Tent",
            "imageUrl": "https://..."
          },
          "quantity": 1
        },
        {
          "item": {
            "id": "uuid",
            "name": "Folding Chair"
          },
          "quantity": 100
        }
      ],
      "createdAt": "2025-01-01T10:00:00Z"
    }
  ]
}
```

---

### POST /packages
Create package template

**Request:**
```json
{
  "name": "Wedding Package - Small",
  "description": "Perfect for weddings up to 100 guests",
  "totalPrice": 2500.00,
  "items": [
    {
      "itemId": "uuid",
      "variantId": "uuid",
      "quantity": 1
    },
    {
      "itemId": "uuid",
      "quantity": 100
    }
  ]
}
```

**Response:** 201 Created

---

### GET /packages/{id}
Get package by ID

**Response:** 200 OK

---

### PUT /packages/{id}
Update package

**Response:** 200 OK

---

### DELETE /packages/{id}
Delete package

**Response:** 204 No Content

---

## 7. DAMAGE TRACKING ENDPOINTS

### GET /damage-reports
Get all damage reports

**Query Params:**
- `page`, `size`, `status`, `itemId`, `sort`

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "item": {
        "id": "uuid",
        "name": "20x20 White Tent",
        "sku": "TENT-20X20-WHT"
      },
      "booking": {
        "id": "uuid",
        "bookingNumber": "BK-2025-001",
        "customerName": "John Smith"
      },
      "damageType": "DAMAGED",
      "quantity": 1,
      "damageDescription": "Torn fabric on one side",
      "repairCost": 150.00,
      "status": "UNDER_REPAIR",
      "reportedAt": "2025-08-23T10:00:00Z",
      "reportedBy": {
        "name": "Jane Doe"
      }
    }
  ],
  "pagination": { ... }
}
```

---

### POST /damage-reports
Create damage report

**Request:**
```json
{
  "itemId": "uuid",
  "variantId": "uuid",
  "bookingId": "uuid",
  "damageType": "DAMAGED",
  "quantity": 1,
  "damageDescription": "Torn fabric on one side",
  "repairCost": 150.00
}
```

**Response:** 201 Created

---

### PATCH /damage-reports/{id}/status
Update damage status

**Request:**
```json
{
  "status": "REPAIRED",
  "repairedAt": "2025-08-25T15:00:00Z"
}
```

**Response:** 200 OK

---

## 8. REPORTS ENDPOINTS

### GET /reports/inventory-utilization
Get inventory utilization report

**Query Params:**
- `startDate` (required)
- `endDate` (required)
- `categoryId` (optional)

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "period": {
      "startDate": "2025-01-01",
      "endDate": "2025-08-15"
    },
    "items": [
      {
        "itemId": "uuid",
        "itemName": "20x20 White Tent",
        "category": "Tents",
        "totalQuantity": 10,
        "totalDays": 227,
        "bookedDays": 156,
        "utilizationRate": 68.7,
        "revenue": 39000.00,
        "timesRented": 52
      }
    ],
    "summary": {
      "averageUtilization": 54.3,
      "totalRevenue": 125000.00
    }
  }
}
```

---

### GET /reports/booking-trends
Get booking trends

**Query Params:**
- `startDate`, `endDate`, `groupBy` (day, week, month)

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "trends": [
      {
        "period": "2025-08",
        "totalBookings": 45,
        "totalRevenue": 125000.00,
        "averageBookingValue": 2777.78,
        "confirmedBookings": 40,
        "canceledBookings": 5
      }
    ]
  }
}
```

---

### GET /reports/most-used-items
Get most used items

**Query Params:**
- `startDate`, `endDate`, `limit` (default: 10)

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "itemId": "uuid",
      "itemName": "Folding Chair",
      "category": "Furniture",
      "timesRented": 156,
      "totalQuantityRented": 7820,
      "revenue": 39100.00
    }
  ]
}
```

---

### GET /reports/least-used-items
Get least used items

**Response:** 200 OK (Similar to most-used)

---

### GET /reports/damage-summary
Get damage summary report

**Query Params:**
- `startDate`, `endDate`

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "totalDamageReports": 23,
    "totalRepairCost": 4500.00,
    "byType": {
      "DAMAGED": 18,
      "LOST": 3,
      "STOLEN": 2
    },
    "byStatus": {
      "REPORTED": 5,
      "UNDER_REPAIR": 8,
      "REPAIRED": 7,
      "WRITTEN_OFF": 3
    },
    "topDamagedItems": [
      {
        "itemName": "20x20 White Tent",
        "damageCount": 5,
        "totalCost": 750.00
      }
    ]
  }
}
```

---

### POST /reports/export
Export report to PDF or CSV

**Request:**
```json
{
  "reportType": "INVENTORY_UTILIZATION",
  "format": "PDF",
  "startDate": "2025-01-01",
  "endDate": "2025-08-15",
  "filters": {
    "categoryId": "uuid"
  }
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "downloadUrl": "https://...",
    "expiresAt": "2025-08-16T10:00:00Z"
  }
}
```

---

## 9. SUBSCRIPTION & BILLING ENDPOINTS

### GET /subscriptions/current
Get current subscription

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "plan": "PROFESSIONAL",
    "status": "ACTIVE",
    "billingCycle": "MONTHLY",
    "currentPeriodStart": "2025-08-01T00:00:00Z",
    "currentPeriodEnd": "2025-09-01T00:00:00Z",
    "trialEnd": null,
    "cancelAt": null,
    "features": {
      "maxBookings": -1,
      "reports": true,
      "multiUser": true,
      "prioritySupport": false
    },
    "usage": {
      "bookingsThisMonth": 23,
      "totalUsers": 3
    }
  }
}
```

---

### POST /subscriptions/upgrade
Upgrade subscription plan

**Request:**
```json
{
  "plan": "BUSINESS",
  "billingCycle": "ANNUAL"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "subscription": { ... },
    "prorationAmount": 350.00,
    "nextBillingDate": "2025-09-01"
  },
  "message": "Subscription upgraded successfully"
}
```

---

### POST /subscriptions/downgrade
Downgrade subscription plan

**Request:**
```json
{
  "plan": "STARTER"
}
```

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "subscription": { ... },
    "effectiveDate": "2025-09-01"
  },
  "message": "Subscription will be downgraded at the end of current period"
}
```

---

### POST /subscriptions/cancel
Cancel subscription

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "subscription": {
      "status": "ACTIVE",
      "cancelAt": "2025-09-01T00:00:00Z"
    }
  },
  "message": "Subscription will be canceled at the end of current period"
}
```

---

### POST /subscriptions/reactivate
Reactivate canceled subscription

**Response:** 200 OK

---

### POST /subscriptions/billing-portal
Create Stripe billing portal session

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "url": "https://billing.stripe.com/session/..."
  }
}
```

---

### GET /billing/history
Get billing history

**Query Params:**
- `page`, `size`

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "invoiceNumber": "INV-2025-08",
      "amount": 39.00,
      "currency": "USD",
      "status": "PAID",
      "invoicePdfUrl": "https://...",
      "periodStart": "2025-08-01",
      "periodEnd": "2025-09-01",
      "paidAt": "2025-08-01T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

---

### POST /webhooks/stripe
Stripe webhook endpoint (for internal use)

**Request:** (Stripe webhook payload)

**Response:** 200 OK

---

## 10. ORGANIZATION & USER MANAGEMENT

### GET /organization
Get current organization

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "name": "ABC Tent Rentals",
    "slug": "abc-tent-rentals",
    "email": "info@abcrentals.com",
    "phone": "+1234567890",
    "address": "123 Main St",
    "city": "New York",
    "state": "NY",
    "postalCode": "10001",
    "country": "USA",
    "timezone": "America/New_York",
    "currency": "USD",
    "isActive": true,
    "trialEndsAt": null,
    "createdAt": "2025-01-01T10:00:00Z"
  }
}
```

---

### PUT /organization
Update organization

**Request:**
```json
{
  "name": "ABC Tent Rentals LLC",
  "email": "info@abcrentals.com",
  "phone": "+1234567890",
  "address": "123 Main St",
  "city": "New York",
  "state": "NY",
  "postalCode": "10001",
  "timezone": "America/New_York"
}
```

**Response:** 200 OK

---

### GET /users
Get all users in organization

**Response:** 200 OK
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "firstName": "John",
      "lastName": "Doe",
      "email": "john@abcrentals.com",
      "phone": "+1234567890",
      "role": "OWNER",
      "isActive": true,
      "emailVerified": true,
      "lastLoginAt": "2025-08-15T09:30:00Z",
      "createdAt": "2025-01-01T10:00:00Z"
    }
  ]
}
```

---

### POST /users
Invite new user

**Request:**
```json
{
  "firstName": "Jane",
  "lastName": "Smith",
  "email": "jane@abcrentals.com",
  "role": "STAFF"
}
```

**Response:** 201 Created

---

### PUT /users/{id}
Update user

**Response:** 200 OK

---

### DELETE /users/{id}
Deactivate user

**Response:** 204 No Content

---

## 11. DASHBOARD & ANALYTICS

### GET /dashboard/stats
Get dashboard statistics

**Response:** 200 OK
```json
{
  "success": true,
  "data": {
    "totalBookings": 245,
    "confirmedBookings": 210,
    "upcomingBookings": 18,
    "totalRevenue": 125000.00,
    "revenueThisMonth": 23500.00,
    "activeItems": 156,
    "damagedItems": 8,
    "utilizationRate": 54.3,
    "recentBookings": [...],
    "upcomingEvents": [...]
  }
}
```

---

## Error Codes

| Code | Status | Description |
|------|--------|-------------|
| VALIDATION_ERROR | 400 | Invalid request data |
| UNAUTHORIZED | 401 | Authentication required |
| FORBIDDEN | 403 | Insufficient permissions |
| NOT_FOUND | 404 | Resource not found |
| CONFLICT | 409 | Item not available / Already exists |
| FEATURE_NOT_AVAILABLE | 403 | Plan upgrade required |
| TRIAL_EXPIRED | 403 | Free trial has ended |
| SUBSCRIPTION_INACTIVE | 403 | Subscription is inactive |
| RATE_LIMIT_EXCEEDED | 429 | Too many requests |
| INTERNAL_ERROR | 500 | Server error |
