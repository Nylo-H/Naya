-- Fix: Hibernate maps int to INTEGER, not SMALLINT
ALTER TABLE reviews ALTER COLUMN rating TYPE INTEGER;
