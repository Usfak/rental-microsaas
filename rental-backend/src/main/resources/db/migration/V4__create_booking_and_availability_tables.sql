-- V4__create_booking_and_availability_tables.sql
-- Create booking, quote, and availability lock tables

-- Bookings table
CREATE TABLE bookings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    booking_number VARCHAR(50) UNIQUE NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_email VARCHAR(255),
    customer_phone VARCHAR(50),
    event_name VARCHAR(255),
    event_type VARCHAR(100),
    delivery_date DATE NOT NULL,
    event_date DATE NOT NULL,
    pickup_date DATE NOT NULL,
    delivery_address TEXT,
    delivery_city VARCHAR(100),
    delivery_state VARCHAR(100),
    delivery_postal_code VARCHAR(20),
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    total_amount DECIMAL(10, 2),
    deposit_amount DECIMAL(10, 2),
    balance_amount DECIMAL(10, 2),
    payment_status VARCHAR(50) DEFAULT 'PENDING',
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
    CONSTRAINT bookings_payment_status_check CHECK (
        payment_status IN ('PENDING', 'PARTIAL', 'PAID')
    ),
    CONSTRAINT bookings_date_check CHECK (delivery_date <= event_date AND event_date <= pickup_date)
);

-- Booking items table
CREATE TABLE booking_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(10, 2),
    total_price DECIMAL(10, 2),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Quotes table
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
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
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

-- Quote items table
CREATE TABLE quote_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL REFERENCES quotes(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(10, 2),
    total_price DECIMAL(10, 2),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Availability locks table (CRITICAL for preventing double-booking)
CREATE TABLE availability_locks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id),
    item_variant_id UUID REFERENCES item_variants(id),
    booking_id UUID REFERENCES bookings(id),
    quote_id UUID REFERENCES quotes(id),
    lock_type VARCHAR(50) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    expires_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT availability_locks_type_check CHECK (lock_type IN ('BOOKING', 'QUOTE_HOLD')),
    CONSTRAINT availability_locks_date_check CHECK (start_date <= end_date),
    CONSTRAINT availability_locks_reference_check CHECK (
        (lock_type = 'BOOKING' AND booking_id IS NOT NULL AND quote_id IS NULL) OR
        (lock_type = 'QUOTE_HOLD' AND quote_id IS NOT NULL AND booking_id IS NULL)
    )
);

-- Indexes for performance (CRITICAL)
CREATE INDEX idx_bookings_organization_id ON bookings(organization_id);
CREATE INDEX idx_bookings_status ON bookings(status);
CREATE INDEX idx_bookings_delivery_date ON bookings(delivery_date);
CREATE INDEX idx_bookings_event_date ON bookings(event_date);
CREATE INDEX idx_bookings_pickup_date ON bookings(pickup_date);
CREATE INDEX idx_bookings_created_at ON bookings(created_at DESC);
CREATE INDEX idx_bookings_booking_number ON bookings(booking_number);

CREATE INDEX idx_booking_items_booking_id ON booking_items(booking_id);
CREATE INDEX idx_booking_items_item_id ON booking_items(item_id);

CREATE INDEX idx_quotes_organization_id ON quotes(organization_id);
CREATE INDEX idx_quotes_status ON quotes(status);
CREATE INDEX idx_quotes_valid_until ON quotes(valid_until);
CREATE INDEX idx_quotes_created_at ON quotes(created_at DESC);

CREATE INDEX idx_quote_items_quote_id ON quote_items(quote_id);
CREATE INDEX idx_quote_items_item_id ON quote_items(item_id);

-- CRITICAL indexes for availability engine performance
CREATE INDEX idx_availability_locks_organization_id ON availability_locks(organization_id);
CREATE INDEX idx_availability_locks_item_id ON availability_locks(item_id);
CREATE INDEX idx_availability_locks_dates ON availability_locks(start_date, end_date);
CREATE INDEX idx_availability_locks_booking_id ON availability_locks(booking_id);
CREATE INDEX idx_availability_locks_quote_id ON availability_locks(quote_id);
CREATE INDEX idx_availability_locks_expires_at ON availability_locks(expires_at) 
    WHERE lock_type = 'QUOTE_HOLD';

-- Composite index for availability queries (CRITICAL)
CREATE INDEX idx_availability_locks_item_dates_type ON availability_locks(item_id, start_date, end_date, lock_type);

-- Sequence for booking numbers
CREATE SEQUENCE booking_number_seq START 1;

-- Sequence for quote numbers
CREATE SEQUENCE quote_number_seq START 1;
