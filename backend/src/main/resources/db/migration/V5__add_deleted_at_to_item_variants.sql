-- V5__add_deleted_at_to_item_variants.sql
-- Add deleted_at column to item_variants table for soft deletes

ALTER TABLE item_variants ADD COLUMN deleted_at TIMESTAMP;
