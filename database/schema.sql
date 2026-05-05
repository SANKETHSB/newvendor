-- ====================================================================
-- Smart Vendor and Procurement Management System (VMS)
-- MySQL DDL Script (matches Hibernate auto-generated schema)
-- Run this only if you prefer manual schema creation.
-- Otherwise spring.jpa.hibernate.ddl-auto=update will create tables.
-- ====================================================================

DROP DATABASE IF EXISTS vms_db;
CREATE DATABASE vms_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE vms_db;

-- ============== Users =================
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(40) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    last_login DATETIME NULL,
    created_at DATETIME NULL
);

-- ============== Vendors =================
CREATE TABLE vendors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    company_name VARCHAR(255) NOT NULL,
    gst_number VARCHAR(50) NOT NULL UNIQUE,
    registration_id VARCHAR(100) NOT NULL UNIQUE,
    contact_email VARCHAR(255) NOT NULL,
    contact_phone VARCHAR(50) NULL,
    address VARCHAR(500) NULL,
    status VARCHAR(40) NOT NULL,
    is_compliant BOOLEAN NULL,
    performance_rating DOUBLE NULL,
    registered_at DATETIME NULL,
    CONSTRAINT fk_vendor_user FOREIGN KEY (user_id) REFERENCES users(id)
);

-- ============== Compliance Documents =================
CREATE TABLE compliance_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vendor_id BIGINT NOT NULL,
    document_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_type VARCHAR(100) NOT NULL,
    file_size BIGINT NULL,
    issue_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    version INT NULL,
    compliance_status VARCHAR(40) NULL,
    uploaded_at DATETIME NULL,
    CONSTRAINT fk_doc_vendor FOREIGN KEY (vendor_id) REFERENCES vendors(id) ON DELETE CASCADE
);

-- ============== RFQs =================
CREATE TABLE rfqs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_number VARCHAR(50) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    deadline DATETIME NOT NULL,
    status VARCHAR(40) NOT NULL,
    revision_number INT NULL,
    attachment_path VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME NULL,
    closed_at DATETIME NULL,
    CONSTRAINT fk_rfq_creator FOREIGN KEY (created_by) REFERENCES users(id)
);

CREATE TABLE rfq_line_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    item_name VARCHAR(255) NOT NULL,
    item_description TEXT NULL,
    quantity INT NOT NULL,
    unit VARCHAR(50) NULL,
    CONSTRAINT fk_rfqli_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE
);

CREATE TABLE rfq_invited_vendors (
    rfq_id BIGINT NOT NULL,
    vendor_id BIGINT NOT NULL,
    PRIMARY KEY (rfq_id, vendor_id),
    CONSTRAINT fk_riv_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_riv_vendor FOREIGN KEY (vendor_id) REFERENCES vendors(id) ON DELETE CASCADE
);

CREATE TABLE rfq_revision_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    revision_number INT NULL,
    change_description TEXT NULL,
    changed_field VARCHAR(255) NULL,
    old_value TEXT NULL,
    new_value TEXT NULL,
    changed_by BIGINT NULL,
    changed_at DATETIME NULL,
    CONSTRAINT fk_rev_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id) ON DELETE CASCADE,
    CONSTRAINT fk_rev_user FOREIGN KEY (changed_by) REFERENCES users(id)
);

-- ============== Quotations =================
CREATE TABLE quotations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    vendor_id BIGINT NOT NULL,
    total_price DECIMAL(19,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    tax_amount DECIMAL(19,2) NOT NULL,
    grand_total DECIMAL(19,2) NULL,
    terms_and_conditions TEXT NULL,
    delivery_days INT NULL,
    attachment_path VARCHAR(500) NULL,
    status VARCHAR(40) NOT NULL,
    submitted_at DATETIME NULL,
    UNIQUE KEY uk_rfq_vendor (rfq_id, vendor_id),
    CONSTRAINT fk_quote_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id),
    CONSTRAINT fk_quote_vendor FOREIGN KEY (vendor_id) REFERENCES vendors(id)
);

CREATE TABLE quotation_line_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    quotation_id BIGINT NOT NULL,
    rfq_line_item_id BIGINT NOT NULL,
    unit_price DECIMAL(19,2) NOT NULL,
    quantity INT NOT NULL,
    line_total DECIMAL(19,2) NULL,
    CONSTRAINT fk_qli_q FOREIGN KEY (quotation_id) REFERENCES quotations(id) ON DELETE CASCADE,
    CONSTRAINT fk_qli_rfqli FOREIGN KEY (rfq_line_item_id) REFERENCES rfq_line_items(id)
);

CREATE TABLE quotation_evaluations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    quotation_id BIGINT NOT NULL,
    evaluated_by BIGINT NOT NULL,
    price_score DOUBLE NULL,
    quality_score DOUBLE NULL,
    delivery_score DOUBLE NULL,
    compliance_score DOUBLE NULL,
    total_weighted_score DOUBLE NULL,
    comments TEXT NOT NULL,
    rank_position INT NULL,
    evaluated_at DATETIME NULL,
    CONSTRAINT fk_eval_quote FOREIGN KEY (quotation_id) REFERENCES quotations(id),
    CONSTRAINT fk_eval_user FOREIGN KEY (evaluated_by) REFERENCES users(id)
);

-- ============== Awards & POs =================
CREATE TABLE rfq_awards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL UNIQUE,
    awarded_vendor_id BIGINT NOT NULL,
    awarded_quotation_id BIGINT NOT NULL,
    award_reason TEXT NOT NULL,
    awarded_by BIGINT NOT NULL,
    awarded_at DATETIME NULL,
    CONSTRAINT fk_award_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id),
    CONSTRAINT fk_award_vendor FOREIGN KEY (awarded_vendor_id) REFERENCES vendors(id),
    CONSTRAINT fk_award_quote FOREIGN KEY (awarded_quotation_id) REFERENCES quotations(id),
    CONSTRAINT fk_award_user FOREIGN KEY (awarded_by) REFERENCES users(id)
);

CREATE TABLE purchase_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    po_number VARCHAR(50) NOT NULL UNIQUE,
    rfq_award_id BIGINT NOT NULL UNIQUE,
    vendor_id BIGINT NOT NULL,
    total_amount DECIMAL(19,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    delivery_date DATE NOT NULL,
    status VARCHAR(40) NOT NULL,
    pdf_file_path VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME NULL,
    CONSTRAINT fk_po_award FOREIGN KEY (rfq_award_id) REFERENCES rfq_awards(id),
    CONSTRAINT fk_po_vendor FOREIGN KEY (vendor_id) REFERENCES vendors(id),
    CONSTRAINT fk_po_user FOREIGN KEY (created_by) REFERENCES users(id)
);

CREATE TABLE po_line_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_order_id BIGINT NOT NULL,
    item_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(19,2) NOT NULL,
    line_total DECIMAL(19,2) NULL,
    CONSTRAINT fk_poli_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id) ON DELETE CASCADE
);

-- ============== Audit, Notifications, Roles =================
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    user_name VARCHAR(255) NOT NULL,
    action VARCHAR(40) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT NULL,
    old_value TEXT NULL,
    new_value TEXT NULL,
    ip_address VARCHAR(50) NULL,
    timestamp DATETIME NOT NULL,
    INDEX idx_audit_user (user_id),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_timestamp (timestamp)
);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(40) NULL,
    is_read BOOLEAN NULL,
    email_sent BOOLEAN NULL,
    created_at DATETIME NULL,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE evaluation_weights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL UNIQUE,
    price_weight DOUBLE NOT NULL,
    quality_weight DOUBLE NOT NULL,
    delivery_weight DOUBLE NOT NULL,
    compliance_weight DOUBLE NOT NULL,
    configured_by BIGINT NULL,
    CONSTRAINT fk_ew_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs(id),
    CONSTRAINT fk_ew_user FOREIGN KEY (configured_by) REFERENCES users(id)
);

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(100) NOT NULL UNIQUE,
    is_system_default BOOLEAN NULL
);

CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    module VARCHAR(50) NOT NULL,
    action VARCHAR(40) NOT NULL,
    UNIQUE KEY uk_module_action (module, action)
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

-- ============== Default users (passwords are BCrypt-hashed) =================
-- Default passwords:
--   admin@vms.com / Admin@123
--   manager@vms.com / Manager@123
--   compliance@vms.com / Compliance@123
-- These will be auto-created on first run by DataInitializer if missing.
