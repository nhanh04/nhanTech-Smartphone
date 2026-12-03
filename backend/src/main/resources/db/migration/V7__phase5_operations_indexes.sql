-- Phase 5: Shipping tracking fields for MVP manual fulfillment + operational & performance indexes

ALTER TABLE orders ADD COLUMN tracking_code VARCHAR(100);
ALTER TABLE orders ADD COLUMN carrier_name VARCHAR(100);

CREATE INDEX idx_orders_status_created ON orders(status, created_at DESC);
CREATE INDEX idx_orders_payment_status_created ON orders(payment_status, created_at DESC);
CREATE INDEX idx_orders_created_at ON orders(created_at DESC);

CREATE INDEX idx_users_status_created ON users(status, created_at DESC);
CREATE INDEX idx_user_sessions_expires_at ON user_sessions(expires_at);
CREATE INDEX idx_audit_logs_action_created ON audit_logs(action, created_at DESC);
