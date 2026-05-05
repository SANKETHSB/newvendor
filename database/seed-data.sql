-- ====================================================================
-- VMS Seed Data Script
-- Inserts demo users, vendors, RFQs, quotations, evaluations, awards, POs.
-- Run AFTER schema.sql (or after the backend has started once with
-- ddl-auto=update so all tables exist).
--
-- USAGE:
--   mysql -u root -p vms_db < database/seed-data.sql
--
-- BCrypt hashes used below correspond to:
--   admin@vms.com       -> Admin@123
--   manager@vms.com     -> Manager@123
--   compliance@vms.com  -> Compliance@123
--   vendor1@acme.com    -> Vendor@123
--   vendor2@globex.com  -> Vendor@123
--   vendor3@initech.com -> Vendor@123
-- ====================================================================

USE vms_db;

-- Cleanup in dependency-safe order (skip if you want to preserve existing data)
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE po_line_items;
TRUNCATE TABLE purchase_orders;
TRUNCATE TABLE rfq_awards;
TRUNCATE TABLE quotation_evaluations;
TRUNCATE TABLE evaluation_weights;
TRUNCATE TABLE quotation_line_items;
TRUNCATE TABLE quotations;
TRUNCATE TABLE rfq_revision_history;
TRUNCATE TABLE rfq_invited_vendors;
TRUNCATE TABLE rfq_line_items;
TRUNCATE TABLE rfqs;
TRUNCATE TABLE compliance_documents;
TRUNCATE TABLE notifications;
TRUNCATE TABLE audit_logs;
TRUNCATE TABLE role_permissions;
TRUNCATE TABLE permissions;
TRUNCATE TABLE roles;
TRUNCATE TABLE vendors;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- ====================================================================
-- 1. USERS (BCrypt-hashed passwords)
-- ====================================================================
INSERT INTO users (id, name, email, password, role, is_active, failed_login_attempts, is_locked, created_at) VALUES
(1, 'System Admin',         'admin@vms.com',       '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN',               TRUE, 0, FALSE, NOW()),
(2, 'Procurement Manager',  'manager@vms.com',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'PROCUREMENT_MANAGER', TRUE, 0, FALSE, NOW()),
(3, 'Compliance Officer',   'compliance@vms.com',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'COMPLIANCE_OFFICER',  TRUE, 0, FALSE, NOW()),
(4, 'Acme Industries',      'vendor1@acme.com',    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'VENDOR',              TRUE, 0, FALSE, NOW()),
(5, 'Globex Corporation',   'vendor2@globex.com',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'VENDOR',              TRUE, 0, FALSE, NOW()),
(6, 'Initech Ltd',          'vendor3@initech.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'VENDOR',              TRUE, 0, FALSE, NOW());

-- NOTE: The hash above is a placeholder. Replace it with a real BCrypt hash of
-- your chosen password if these credentials don't work. For development simply
-- rely on the backend's `DataInitializer` which inserts working hashes
-- automatically on first startup.

-- ====================================================================
-- 2. VENDORS
-- ====================================================================
INSERT INTO vendors (id, user_id, company_name, gst_number, registration_id, contact_email, contact_phone, address, status, is_compliant, performance_rating, registered_at) VALUES
(1, 4, 'Acme Industries',    '27ABCDE1234F1Z5', 'REG-ACME-001',    'vendor1@acme.com',    '+91-9000000001', '12 MG Road, Bengaluru, KA',  'APPROVED',          TRUE,  4.50, NOW() - INTERVAL 60 DAY),
(2, 5, 'Globex Corporation', '29FGHIJ5678K2Z6', 'REG-GLOBEX-002',  'vendor2@globex.com',  '+91-9000000002', '5 Park Street, Mumbai, MH',  'APPROVED',          TRUE,  4.20, NOW() - INTERVAL 45 DAY),
(3, 6, 'Initech Ltd',        '07KLMNO9012P3Z7', 'REG-INITECH-003', 'vendor3@initech.com', '+91-9000000003', '88 Sector 18, Gurugram, HR', 'PENDING_APPROVAL',  FALSE, 0.00, NOW() - INTERVAL 5 DAY);

-- ====================================================================
-- 3. COMPLIANCE DOCUMENTS
-- ====================================================================
INSERT INTO compliance_documents (id, vendor_id, document_name, file_path, file_type, file_size, issue_date, expiry_date, version, compliance_status, uploaded_at) VALUES
(1, 1, 'GST Certificate',          'uploads/v1-gst.pdf',     'application/pdf', 124880, '2024-04-01', '2026-03-31', 1, 'VALID',          NOW() - INTERVAL 50 DAY),
(2, 1, 'ISO 9001:2015',            'uploads/v1-iso.pdf',     'application/pdf', 245120, '2023-06-15', '2026-06-14', 1, 'VALID',          NOW() - INTERVAL 49 DAY),
(3, 2, 'GST Certificate',          'uploads/v2-gst.pdf',     'application/pdf', 130000, '2024-01-10', '2026-05-10', 1, 'EXPIRING_SOON',  NOW() - INTERVAL 40 DAY),
(4, 2, 'PAN Card',                 'uploads/v2-pan.pdf',     'application/pdf',  98000, '2020-04-01', '2030-03-31', 1, 'VALID',          NOW() - INTERVAL 39 DAY),
(5, 3, 'GST Certificate',          'uploads/v3-gst.pdf',     'application/pdf', 122000, '2022-04-01', '2025-03-31', 1, 'EXPIRED',        NOW() - INTERVAL 4 DAY);

-- ====================================================================
-- 4. RFQs + LINE ITEMS + INVITED VENDORS
-- ====================================================================
INSERT INTO rfqs (id, rfq_number, title, description, deadline, status, revision_number, created_by, created_at, closed_at) VALUES
(1, 'RFQ-2025-0001', 'Office laptops 25 units',
   'Procurement of 25 business-class laptops, i7/16GB/512GB SSD, 3-yr warranty.',
   NOW() + INTERVAL 7 DAY,  'OPEN',    1, 2, NOW() - INTERVAL 3 DAY, NULL),
(2, 'RFQ-2025-0002', 'Annual stationery contract',
   'Yearly stationery supply for Bengaluru and Hyderabad offices.',
   NOW() + INTERVAL 14 DAY, 'OPEN',    1, 2, NOW() - INTERVAL 2 DAY, NULL),
(3, 'RFQ-2025-0003', 'Server racks (10 units)',
   '10 x 42U server racks with PDUs and cable managers.',
   NOW() - INTERVAL 1 DAY,  'AWARDED', 1, 2, NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 1 DAY);

INSERT INTO rfq_line_items (id, rfq_id, item_name, item_description, quantity, unit) VALUES
(1, 1, 'Laptop',   'Intel i7 13th Gen, 16GB RAM, 512GB SSD',  25, 'pcs'),
(2, 1, 'Docking station', 'USB-C dock with HDMI + Ethernet',  25, 'pcs'),
(3, 2, 'A4 paper ream', '500 sheets, 75 GSM',              500, 'reams'),
(4, 2, 'Ballpoint pen', 'Blue ink, 0.5 mm',              2000, 'pcs'),
(5, 3, 'Server rack', '42U, 800x1000mm, with PDU',           10, 'pcs');

INSERT INTO rfq_invited_vendors (rfq_id, vendor_id) VALUES
(1, 1), (1, 2),
(2, 1), (2, 2),
(3, 1), (3, 2);

-- ====================================================================
-- 5. EVALUATION WEIGHTS (per RFQ)
-- ====================================================================
INSERT INTO evaluation_weights (id, rfq_id, price_weight, quality_weight, delivery_weight, compliance_weight, configured_by) VALUES
(1, 1, 0.40, 0.30, 0.20, 0.10, 2),
(2, 2, 0.50, 0.20, 0.20, 0.10, 2),
(3, 3, 0.40, 0.30, 0.20, 0.10, 2);

-- ====================================================================
-- 6. QUOTATIONS + LINE ITEMS
-- ====================================================================
INSERT INTO quotations (id, rfq_id, vendor_id, total_price, currency, tax_amount, grand_total, terms_and_conditions, delivery_days, status, submitted_at) VALUES
(1, 1, 1, 1875000.00, 'INR', 337500.00, 2212500.00, 'Net 30. 3-yr onsite warranty.',  10, 'SUBMITTED', NOW() - INTERVAL 2 DAY),
(2, 1, 2, 1950000.00, 'INR', 351000.00, 2301000.00, 'Net 45. 3-yr onsite warranty.',  14, 'SUBMITTED', NOW() - INTERVAL 1 DAY),
(3, 3, 1,  650000.00, 'INR', 117000.00,  767000.00, 'Net 30, freight included.',       21, 'ACCEPTED',  NOW() - INTERVAL 25 DAY),
(4, 3, 2,  720000.00, 'INR', 129600.00,  849600.00, 'Net 30.',                         18, 'REJECTED',  NOW() - INTERVAL 24 DAY);

INSERT INTO quotation_line_items (id, quotation_id, rfq_line_item_id, unit_price, quantity, line_total) VALUES
(1, 1, 1, 70000.00, 25, 1750000.00),
(2, 1, 2,  5000.00, 25,  125000.00),
(3, 2, 1, 73000.00, 25, 1825000.00),
(4, 2, 2,  5000.00, 25,  125000.00),
(5, 3, 5, 65000.00, 10,  650000.00),
(6, 4, 5, 72000.00, 10,  720000.00);

-- ====================================================================
-- 7. EVALUATIONS
-- ====================================================================
INSERT INTO quotation_evaluations (id, quotation_id, evaluated_by, price_score, quality_score, delivery_score, compliance_score, total_weighted_score, comments, rank_position, evaluated_at) VALUES
(1, 1, 2, 95.0, 88.0, 90.0, 100.0, 92.40, 'Best price and proven track record.', 1, NOW() - INTERVAL 1 DAY),
(2, 2, 2, 88.0, 90.0, 85.0,  95.0, 88.70, 'Slightly higher cost but excellent quality.', 2, NOW() - INTERVAL 1 DAY),
(3, 3, 2, 92.0, 90.0, 88.0, 100.0, 91.60, 'Most competitive offer.', 1, NOW() - INTERVAL 22 DAY),
(4, 4, 2, 80.0, 85.0, 92.0,  90.0, 83.90, 'Faster delivery but pricier.', 2, NOW() - INTERVAL 22 DAY);

-- ====================================================================
-- 8. AWARDS + PURCHASE ORDERS (RFQ-3 only)
-- ====================================================================
INSERT INTO rfq_awards (id, rfq_id, awarded_vendor_id, awarded_quotation_id, award_reason, awarded_by, awarded_at) VALUES
(1, 3, 1, 3, 'Lowest qualified bid with highest weighted evaluation score.', 2, NOW() - INTERVAL 1 DAY);

INSERT INTO purchase_orders (id, po_number, rfq_award_id, vendor_id, total_amount, currency, delivery_date, status, created_by, created_at) VALUES
(1, 'PO-2025-0001', 1, 1, 767000.00, 'INR', CURDATE() + INTERVAL 21 DAY, 'GENERATED', 2, NOW() - INTERVAL 1 DAY);

INSERT INTO po_line_items (id, purchase_order_id, item_name, quantity, unit_price, line_total) VALUES
(1, 1, 'Server rack', 10, 65000.00, 650000.00);

-- ====================================================================
-- 9. NOTIFICATIONS (sample in-app messages)
-- ====================================================================
INSERT INTO notifications (id, user_id, title, message, type, is_read, email_sent, created_at) VALUES
(1, 2, 'New vendor pending approval', 'Initech Ltd has registered and is awaiting approval.',         'VENDOR_PENDING',     FALSE, TRUE,  NOW() - INTERVAL 5 DAY),
(2, 4, 'You have been invited to an RFQ', 'RFQ-2025-0001 - Office laptops 25 units. Deadline 7 days.', 'RFQ_INVITATION',     FALSE, TRUE,  NOW() - INTERVAL 3 DAY),
(3, 5, 'You have been invited to an RFQ', 'RFQ-2025-0001 - Office laptops 25 units. Deadline 7 days.', 'RFQ_INVITATION',     TRUE,  TRUE,  NOW() - INTERVAL 3 DAY),
(4, 4, 'Congratulations - RFQ Awarded',   'Your quotation for RFQ-2025-0003 has been accepted.',       'AWARD',              FALSE, TRUE,  NOW() - INTERVAL 1 DAY),
(5, 1, 'Compliance document expired',     'Initech Ltd GST certificate has expired.',                  'COMPLIANCE_EXPIRED', FALSE, FALSE, NOW() - INTERVAL 4 DAY);

-- ====================================================================
-- 10. AUDIT LOGS (sample trail)
-- ====================================================================
INSERT INTO audit_logs (user_id, user_name, action, entity_type, entity_id, old_value, new_value, ip_address, timestamp) VALUES
(1, 'System Admin',        'LOGIN',   'User',    1,    NULL,                     NULL,                                 '127.0.0.1', NOW() - INTERVAL 1 HOUR),
(1, 'System Admin',        'APPROVE', 'Vendor',  1,    'PENDING_APPROVAL',       'APPROVED',                            '127.0.0.1', NOW() - INTERVAL 60 DAY),
(1, 'System Admin',        'APPROVE', 'Vendor',  2,    'PENDING_APPROVAL',       'APPROVED',                            '127.0.0.1', NOW() - INTERVAL 45 DAY),
(2, 'Procurement Manager', 'CREATE',  'RFQ',     1,    NULL,                     'RFQ-2025-0001',                       '127.0.0.1', NOW() - INTERVAL 3 DAY),
(2, 'Procurement Manager', 'CREATE',  'RFQ',     3,    NULL,                     'RFQ-2025-0003',                       '127.0.0.1', NOW() - INTERVAL 30 DAY),
(2, 'Procurement Manager', 'AWARD',   'RFQ',     3,    'OPEN',                   'AWARDED',                             '127.0.0.1', NOW() - INTERVAL 1 DAY);

-- ====================================================================
-- 11. ROLES & PERMISSIONS
-- ====================================================================
INSERT INTO roles (id, role_name, is_system_default) VALUES
(1, 'ADMIN',               TRUE),
(2, 'PROCUREMENT_MANAGER', TRUE),
(3, 'VENDOR',              TRUE),
(4, 'COMPLIANCE_OFFICER',  TRUE);

INSERT INTO permissions (id, module, action) VALUES
(1, 'VENDOR',     'CREATE'),
(2, 'VENDOR',     'READ'),
(3, 'VENDOR',     'UPDATE'),
(4, 'VENDOR',     'APPROVE'),
(5, 'RFQ',        'CREATE'),
(6, 'RFQ',        'READ'),
(7, 'RFQ',        'UPDATE'),
(8, 'RFQ',        'AWARD'),
(9, 'QUOTATION',  'CREATE'),
(10,'QUOTATION',  'READ'),
(11,'QUOTATION',  'EVALUATE'),
(12,'PO',         'CREATE'),
(13,'PO',         'READ'),
(14,'PO',         'UPDATE'),
(15,'AUDIT',      'READ'),
(16,'USER',       'CREATE'),
(17,'USER',       'READ'),
(18,'USER',       'UPDATE');

-- Admin: every permission
INSERT INTO role_permissions (role_id, permission_id)
SELECT 1, id FROM permissions;

-- Procurement Manager: vendor read + RFQ/quotation/PO + audit read
INSERT INTO role_permissions (role_id, permission_id) VALUES
(2,2),(2,4),(2,5),(2,6),(2,7),(2,8),(2,10),(2,11),(2,12),(2,13),(2,14),(2,15);

-- Vendor: read RFQs assigned, create + read own quotations, read own POs
INSERT INTO role_permissions (role_id, permission_id) VALUES
(3,6),(3,9),(3,10),(3,13);

-- Compliance Officer: read vendor, audit read, RFQ read
INSERT INTO role_permissions (role_id, permission_id) VALUES
(4,2),(4,6),(4,15);

-- Reset auto_increment counters so subsequent app inserts continue from sane numbers
ALTER TABLE users                  AUTO_INCREMENT = 100;
ALTER TABLE vendors                AUTO_INCREMENT = 100;
ALTER TABLE compliance_documents   AUTO_INCREMENT = 100;
ALTER TABLE rfqs                   AUTO_INCREMENT = 100;
ALTER TABLE rfq_line_items         AUTO_INCREMENT = 100;
ALTER TABLE quotations             AUTO_INCREMENT = 100;
ALTER TABLE quotation_line_items   AUTO_INCREMENT = 100;
ALTER TABLE quotation_evaluations  AUTO_INCREMENT = 100;
ALTER TABLE evaluation_weights     AUTO_INCREMENT = 100;
ALTER TABLE rfq_awards             AUTO_INCREMENT = 100;
ALTER TABLE purchase_orders        AUTO_INCREMENT = 100;
ALTER TABLE po_line_items          AUTO_INCREMENT = 100;
ALTER TABLE notifications          AUTO_INCREMENT = 100;
ALTER TABLE audit_logs             AUTO_INCREMENT = 100;
ALTER TABLE roles                  AUTO_INCREMENT = 100;
ALTER TABLE permissions            AUTO_INCREMENT = 100;

-- Done. Run database/sample-queries.sql to explore the data.
SELECT 'Seed data inserted successfully.' AS status;
