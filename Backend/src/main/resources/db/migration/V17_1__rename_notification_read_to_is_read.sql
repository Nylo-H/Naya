-- Fix: 'read' is a SQL reserved word in standard SQL — rename to 'is_read'
ALTER TABLE notifications RENAME COLUMN read TO is_read;
