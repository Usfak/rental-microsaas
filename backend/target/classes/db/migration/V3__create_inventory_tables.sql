-- V3__create_inventory_tables.sql
-- Create inventory management tables

-- Categories table
CREATE TABLE categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parent_category_id UUID REFERENCES categories(id) ON DELETE SET NULL,
    sort_order INT DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    deleted_at TIMESTAMP,
    CONSTRAINT categories_unique_name_per_org UNIQUE(organization_id, name, deleted_at)
);

-- Items table
CREATE TABLE items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    category_id UUID REFERENCES categories(id) ON DELETE SET NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    sku VARCHAR(100),
    total_quantity INT NOT NULL DEFAULT 0 CHECK (total_quantity >= 0),
    available_quantity INT NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    damaged_quantity INT DEFAULT 0 CHECK (damaged_quantity >= 0),
    lost_quantity INT DEFAULT 0 CHECK (lost_quantity >= 0),
    under_repair_quantity INT DEFAULT 0 CHECK (under_repair_quantity >= 0),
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
    CONSTRAINT items_unique_sku_per_org UNIQUE(organization_id, sku, deleted_at)
);

-- Item variants table
CREATE TABLE item_variants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    variant_name VARCHAR(255) NOT NULL,
    variant_type VARCHAR(50),
    sku VARCHAR(100),
    quantity INT NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    price_adjustment DECIMAL(10, 2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT item_variants_unique_name_per_item UNIQUE(item_id, variant_name)
);

-- Inventory transactions table (audit trail)
CREATE TABLE inventory_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    item_id UUID NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    transaction_type VARCHAR(50) NOT NULL CHECK (
        transaction_type IN ('ADDED', 'REMOVED', 'DAMAGED', 'LOST', 'REPAIRED', 'ADJUSTED')
    ),
    quantity INT NOT NULL,
    previous_quantity INT,
    new_quantity INT,
    reason TEXT,
    reference_type VARCHAR(50),
    reference_id UUID,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id)
);

-- Indexes for performance
CREATE INDEX idx_categories_organization_id ON categories(organization_id);
CREATE INDEX idx_categories_parent_id ON categories(parent_category_id);
CREATE INDEX idx_categories_is_active ON categories(is_active);

CREATE INDEX idx_items_organization_id ON items(organization_id);
CREATE INDEX idx_items_category_id ON items(category_id);
CREATE INDEX idx_items_sku ON items(sku);
CREATE INDEX idx_items_is_active ON items(is_active);
CREATE INDEX idx_items_name ON items(name);

CREATE INDEX idx_item_variants_item_id ON item_variants(item_id);

CREATE INDEX idx_inventory_transactions_organization_id ON inventory_transactions(organization_id);
CREATE INDEX idx_inventory_transactions_item_id ON inventory_transactions(item_id);
CREATE INDEX idx_inventory_transactions_created_at ON inventory_transactions(created_at DESC);
CREATE INDEX idx_inventory_transactions_type ON inventory_transactions(transaction_type);
