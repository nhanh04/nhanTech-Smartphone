-- Remove inventory view & management permissions from STAFF role
DELETE FROM role_permissions
WHERE role_id IN (SELECT id FROM roles WHERE code = 'STAFF')
  AND permission_id IN (SELECT id FROM permissions WHERE code IN ('INVENTORY_READ', 'INVENTORY_WRITE'));
