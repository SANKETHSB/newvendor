-- ====================================================================
-- VMS Sample Queries
-- A reference catalog of useful SELECT statements you can run against
-- the seeded data in vms_db.
--
-- USAGE:
--   USE vms_db;
--   -- Then run any individual query block below.
-- ====================================================================

USE vms_db;

-- ====================================================================
-- A. BASIC LISTINGS
-- ====================================================================

-- A1. All users with their role
SELECT id, name, email, role, is_active, is_locked, last_login
FROM users
ORDER BY role, name;

-- A2. All vendors with their owning user account
SELECT v.id, v.company_name, v.gst_number, v.status,
       v.is_compliant, v.performance_rating,
       u.email AS account_email, v.registered_at
FROM vendors v
JOIN users u ON u.id = v.user_id
ORDER BY v.registered_at DESC;

-- A3. All RFQs with creator name and number of invited vendors
SELECT r.rfq_number, r.title, r.status, r.deadline,
       u.name AS created_by,
       (SELECT COUNT(*) FROM rfq_invited_vendors riv WHERE riv.rfq_id = r.id) AS invited_count,
       (SELECT COUNT(*) FROM quotations q WHERE q.rfq_id = r.id)              AS quotations_received
FROM rfqs r
JOIN users u ON u.id = r.created_by
ORDER BY r.created_at DESC;

-- ====================================================================
-- B. VENDOR INSIGHTS
-- ====================================================================

-- B1. Pending vendor approvals
SELECT id, company_name, gst_number, contact_email, registered_at
FROM vendors
WHERE status = 'PENDING_APPROVAL'
ORDER BY registered_at;

-- B2. Vendors with compliance documents expiring in the next 30 days
SELECT v.company_name, c.document_name, c.expiry_date,
       DATEDIFF(c.expiry_date, CURDATE()) AS days_to_expiry
FROM compliance_documents c
JOIN vendors v ON v.id = c.vendor_id
WHERE c.expiry_date BETWEEN CURDATE() AND CURDATE() + INTERVAL 30 DAY
ORDER BY days_to_expiry;

-- B3. Vendors with at least one expired compliance document
SELECT DISTINCT v.id, v.company_name, v.status
FROM vendors v
JOIN compliance_documents c ON c.vendor_id = v.id
WHERE c.compliance_status = 'EXPIRED' OR c.expiry_date < CURDATE();

-- B4. Vendor performance leaderboard
SELECT v.company_name,
       v.performance_rating,
       COUNT(DISTINCT q.rfq_id)                                   AS rfqs_participated,
       COUNT(DISTINCT a.rfq_id)                                   AS rfqs_won,
       ROUND(COUNT(DISTINCT a.rfq_id) /
             NULLIF(COUNT(DISTINCT q.rfq_id), 0) * 100, 1)        AS win_pct
FROM vendors v
LEFT JOIN quotations q ON q.vendor_id = v.id
LEFT JOIN rfq_awards a ON a.awarded_vendor_id = v.id
GROUP BY v.id, v.company_name, v.performance_rating
ORDER BY win_pct DESC, rfqs_won DESC;

-- ====================================================================
-- C. RFQ / QUOTATION ANALYSIS
-- ====================================================================

-- C1. Open RFQs with deadline approaching (next 7 days)
SELECT rfq_number, title, deadline,
       TIMESTAMPDIFF(HOUR, NOW(), deadline) AS hours_left
FROM rfqs
WHERE status = 'OPEN' AND deadline BETWEEN NOW() AND NOW() + INTERVAL 7 DAY
ORDER BY deadline;

-- C2. Quotation comparison for a single RFQ (id = 1)
SELECT v.company_name AS vendor,
       q.total_price, q.tax_amount, q.grand_total, q.currency,
       q.delivery_days, q.status,
       e.price_score, e.quality_score, e.delivery_score, e.compliance_score,
       e.total_weighted_score, e.rank_position
FROM quotations q
JOIN vendors v             ON v.id = q.vendor_id
LEFT JOIN quotation_evaluations e ON e.quotation_id = q.id
WHERE q.rfq_id = 1
ORDER BY e.rank_position IS NULL, e.rank_position, q.grand_total;

-- C3. RFQs that received zero quotations
SELECT r.rfq_number, r.title, r.deadline, r.status
FROM rfqs r
LEFT JOIN quotations q ON q.rfq_id = r.id
WHERE q.id IS NULL;

-- C4. Lowest bid per RFQ (for cost benchmarking)
SELECT r.rfq_number, r.title,
       MIN(q.grand_total) AS lowest_bid,
       MAX(q.grand_total) AS highest_bid,
       AVG(q.grand_total) AS avg_bid,
       COUNT(q.id)        AS bids_received
FROM rfqs r
LEFT JOIN quotations q ON q.rfq_id = r.id
GROUP BY r.id, r.rfq_number, r.title
ORDER BY r.rfq_number;

-- ====================================================================
-- D. AWARDS & PURCHASE ORDERS
-- ====================================================================

-- D1. Awarded RFQs with full breakdown
SELECT r.rfq_number, r.title,
       v.company_name AS awarded_vendor,
       q.grand_total  AS award_amount,
       a.award_reason,
       u.name         AS awarded_by,
       a.awarded_at
FROM rfq_awards a
JOIN rfqs r       ON r.id = a.rfq_id
JOIN vendors v    ON v.id = a.awarded_vendor_id
JOIN quotations q ON q.id = a.awarded_quotation_id
JOIN users u      ON u.id = a.awarded_by
ORDER BY a.awarded_at DESC;

-- D2. Purchase orders by status
SELECT status, COUNT(*) AS count, SUM(total_amount) AS total_value
FROM purchase_orders
GROUP BY status
ORDER BY count DESC;

-- D3. Upcoming PO deliveries (next 30 days)
SELECT po.po_number, v.company_name, po.delivery_date, po.total_amount, po.status
FROM purchase_orders po
JOIN vendors v ON v.id = po.vendor_id
WHERE po.delivery_date BETWEEN CURDATE() AND CURDATE() + INTERVAL 30 DAY
ORDER BY po.delivery_date;

-- D4. Total spend per vendor (all currencies grouped)
SELECT v.company_name,
       po.currency,
       COUNT(po.id)        AS po_count,
       SUM(po.total_amount) AS total_spend
FROM purchase_orders po
JOIN vendors v ON v.id = po.vendor_id
GROUP BY v.id, v.company_name, po.currency
ORDER BY total_spend DESC;

-- ====================================================================
-- E. PROCUREMENT DASHBOARD METRICS (single roll-up)
-- ====================================================================
SELECT
  (SELECT COUNT(*) FROM vendors)                                      AS total_vendors,
  (SELECT COUNT(*) FROM vendors WHERE status='APPROVED')              AS approved_vendors,
  (SELECT COUNT(*) FROM vendors WHERE status='PENDING_APPROVAL')      AS pending_approvals,
  (SELECT COUNT(*) FROM rfqs    WHERE status='OPEN')                  AS open_rfqs,
  (SELECT COUNT(*) FROM rfqs    WHERE status='CLOSED')                AS closed_rfqs,
  (SELECT COUNT(*) FROM rfqs    WHERE status='AWARDED')               AS awarded_rfqs,
  (SELECT COUNT(*) FROM purchase_orders)                              AS total_pos,
  (SELECT IFNULL(SUM(total_amount),0) FROM purchase_orders)           AS total_spend,
  (SELECT ROUND(AVG(TIMESTAMPDIFF(DAY, created_at, closed_at)),2)
     FROM rfqs WHERE closed_at IS NOT NULL)                           AS avg_rfq_cycle_days;

-- ====================================================================
-- F. AUDIT TRAIL
-- ====================================================================

-- F1. Most recent 50 audit events
SELECT timestamp, user_name, action, entity_type, entity_id, ip_address,
       LEFT(IFNULL(new_value, old_value), 80) AS detail
FROM audit_logs
ORDER BY timestamp DESC
LIMIT 50;

-- F2. Failed login attempts in the last 24 hours
SELECT user_name, ip_address, COUNT(*) AS attempts, MAX(timestamp) AS last_attempt
FROM audit_logs
WHERE action = 'LOGIN_FAILED' AND timestamp >= NOW() - INTERVAL 1 DAY
GROUP BY user_name, ip_address
ORDER BY attempts DESC;

-- F3. Activity per user this month
SELECT user_name, action, COUNT(*) AS count
FROM audit_logs
WHERE timestamp >= DATE_FORMAT(NOW(), '%Y-%m-01')
GROUP BY user_name, action
ORDER BY user_name, count DESC;

-- ====================================================================
-- G. NOTIFICATIONS
-- ====================================================================

-- G1. Unread count per user
SELECT u.name, u.email, COUNT(n.id) AS unread
FROM users u
LEFT JOIN notifications n ON n.user_id = u.id AND n.is_read = FALSE
GROUP BY u.id, u.name, u.email
ORDER BY unread DESC;

-- G2. Notifications that failed to send by email
SELECT n.id, u.email, n.title, n.created_at
FROM notifications n
JOIN users u ON u.id = n.user_id
WHERE n.email_sent = FALSE
ORDER BY n.created_at DESC;

-- ====================================================================
-- H. ROLE-BASED ACCESS CONTROL CHECKS
-- ====================================================================

-- H1. Permissions assigned to each role
SELECT r.role_name, p.module, p.action
FROM roles r
JOIN role_permissions rp ON rp.role_id = r.id
JOIN permissions p       ON p.id       = rp.permission_id
ORDER BY r.role_name, p.module, p.action;

-- H2. Find users who can perform a specific action (e.g. RFQ:AWARD)
SELECT DISTINCT u.id, u.name, u.email, u.role
FROM users u
JOIN roles r            ON r.role_name = u.role
JOIN role_permissions rp ON rp.role_id = r.id
JOIN permissions p       ON p.id = rp.permission_id
WHERE p.module = 'RFQ' AND p.action = 'AWARD' AND u.is_active = TRUE;

-- ====================================================================
-- I. AD-HOC DATA EXPLORATION
-- ====================================================================

-- I1. Search vendors by keyword (name / GST / reg id) — change @kw as needed
SET @kw = 'acme';
SELECT id, company_name, gst_number, registration_id, contact_email, status
FROM vendors
WHERE company_name     LIKE CONCAT('%', @kw, '%')
   OR gst_number       LIKE CONCAT('%', @kw, '%')
   OR registration_id  LIKE CONCAT('%', @kw, '%');

-- I2. Quotations awaiting evaluation
SELECT q.id, r.rfq_number, v.company_name, q.grand_total, q.submitted_at
FROM quotations q
JOIN rfqs r    ON r.id = q.rfq_id
JOIN vendors v ON v.id = q.vendor_id
LEFT JOIN quotation_evaluations e ON e.quotation_id = q.id
WHERE e.id IS NULL
ORDER BY q.submitted_at;

-- I3. Vendors invited to RFQs but never submitted a quotation
SELECT r.rfq_number, v.company_name AS missing_vendor
FROM rfq_invited_vendors riv
JOIN rfqs    r ON r.id = riv.rfq_id
JOIN vendors v ON v.id = riv.vendor_id
LEFT JOIN quotations q ON q.rfq_id = riv.rfq_id AND q.vendor_id = riv.vendor_id
WHERE q.id IS NULL
ORDER BY r.rfq_number, v.company_name;
