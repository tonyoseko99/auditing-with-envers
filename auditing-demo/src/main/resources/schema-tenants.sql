-- DDL run against each tenant database at startup to create minimal tables for development/testing.
-- Adjust as needed. Remove this when you use Flyway in production.

CREATE TABLE IF NOT EXISTS members (
  id BIGSERIAL PRIMARY KEY,
  first_name VARCHAR(255),
  last_name VARCHAR(255),
  email VARCHAR(255),
  phone_number VARCHAR(50),
  street VARCHAR(255) NULL,
  city VARCHAR(255) NULL,
  state VARCHAR(255) NULL,
  zip_code VARCHAR(255) NULL
);

CREATE TABLE IF NOT EXISTS policies (
  id BIGSERIAL PRIMARY KEY,
  member_id BIGINT,
  product_name VARCHAR(255),
  premium NUMERIC,
  start_date DATE,
  end_date DATE,
  policy_status VARCHAR(50),
  CONSTRAINT fk_policy_member FOREIGN KEY(member_id) REFERENCES members(id)
);

CREATE TABLE IF NOT EXISTS claims (
  id BIGSERIAL PRIMARY KEY,
  claim_number VARCHAR(100),
  description TEXT,
  amount DOUBLE PRECISION
);

-- Revision entity table used by Envers custom revision entity
CREATE SEQUENCE IF NOT EXISTS custom_revision_entity_SEQ;

CREATE TABLE IF NOT EXISTS custom_revision_entity (
  id INTEGER PRIMARY KEY DEFAULT nextval('custom_revision_entity_SEQ'),
  timestamp BIGINT,
  username VARCHAR(255)
);

-- Add columns to store tenant id and JSON diffs per revision
ALTER TABLE custom_revision_entity ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(100);
ALTER TABLE custom_revision_entity ADD COLUMN IF NOT EXISTS changes JSONB;

-- Create a lightweight audit events table that stores structured JSON diffs (useful for separate reporting)
CREATE TABLE IF NOT EXISTS audit_events (
  id BIGSERIAL PRIMARY KEY,
  tenant_id VARCHAR(100),
  entity_name VARCHAR(255),
  entity_id VARCHAR(100),
  rev INTEGER,
  timestamp BIGINT,
  username VARCHAR(255),
  changes JSONB
);

-- Simple audit tables (Envers normally manages these columns; this provides minimal structure for development)
CREATE TABLE IF NOT EXISTS members_aud (
  id BIGINT,
  first_name VARCHAR(255),
  last_name VARCHAR(255),
  email VARCHAR(255),
  phone_number VARCHAR(50),
  rev INTEGER NOT NULL,
  revtype SMALLINT,
  PRIMARY KEY(id, rev)
);

-- Ensure audit table has address columns (idempotent for existing DBs)
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS street VARCHAR(255);
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS city VARCHAR(255);
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS state VARCHAR(255);
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS zip_code VARCHAR(255);

-- Add per-property modified flag columns (Envers global_with_modified_flag will set these)
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS first_name_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS last_name_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS email_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS phone_number_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS street_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS city_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS state_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE members_aud ADD COLUMN IF NOT EXISTS zip_code_MOD BOOLEAN DEFAULT FALSE;

-- Ensure base members table also has address columns (idempotent)
ALTER TABLE members ADD COLUMN IF NOT EXISTS street VARCHAR(255);
ALTER TABLE members ADD COLUMN IF NOT EXISTS city VARCHAR(255);
ALTER TABLE members ADD COLUMN IF NOT EXISTS state VARCHAR(255);
ALTER TABLE members ADD COLUMN IF NOT EXISTS zip_code VARCHAR(255);

CREATE TABLE IF NOT EXISTS policies_aud (
  id BIGINT,
  member_id BIGINT,
  product_name VARCHAR(255),
  premium NUMERIC,
  start_date DATE,
  end_date DATE,
  policy_status VARCHAR(50),
  rev INTEGER NOT NULL,
  revtype SMALLINT,
  PRIMARY KEY(id, rev)
);

ALTER TABLE policies_aud ADD COLUMN IF NOT EXISTS product_name_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policies_aud ADD COLUMN IF NOT EXISTS premium_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policies_aud ADD COLUMN IF NOT EXISTS start_date_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policies_aud ADD COLUMN IF NOT EXISTS end_date_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policies_aud ADD COLUMN IF NOT EXISTS policy_status_MOD BOOLEAN DEFAULT FALSE;

-- Added: alternate audit table name that Envers may expect (entity-name based)
CREATE TABLE IF NOT EXISTS policy_entity_aud (
  id BIGINT,
  member_id BIGINT,
  product_name VARCHAR(255),
  premium NUMERIC,
  start_date DATE,
  end_date DATE,
  policy_status VARCHAR(50),
  rev INTEGER NOT NULL,
  revtype SMALLINT,
  PRIMARY KEY(id, rev)
);

ALTER TABLE policy_entity_aud ADD COLUMN IF NOT EXISTS product_name_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policy_entity_aud ADD COLUMN IF NOT EXISTS premium_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policy_entity_aud ADD COLUMN IF NOT EXISTS start_date_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policy_entity_aud ADD COLUMN IF NOT EXISTS end_date_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE policy_entity_aud ADD COLUMN IF NOT EXISTS policy_status_MOD BOOLEAN DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS claims_aud (
  id BIGINT,
  claim_number VARCHAR(100),
  description TEXT,
  amount DOUBLE PRECISION,
  rev INTEGER NOT NULL,
  revtype SMALLINT,
  PRIMARY KEY(id, rev)
);

ALTER TABLE claims_aud ADD COLUMN IF NOT EXISTS claim_number_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE claims_aud ADD COLUMN IF NOT EXISTS description_MOD BOOLEAN DEFAULT FALSE;
ALTER TABLE claims_aud ADD COLUMN IF NOT EXISTS amount_MOD BOOLEAN DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS member_policies_aud (
  member_id BIGINT,
  policy_id BIGINT,
  rev INTEGER NOT NULL,
  revtype SMALLINT,
  PRIMARY KEY (member_id, policy_id, rev)
);

-- Element collection table for PolicyEntity.coverageTypes
CREATE TABLE IF NOT EXISTS policy_entity_coverage_types (
  policy_entity_id BIGINT,
  coverage_types VARCHAR(255)
);

-- Audit table for the collection (Envers style)
CREATE TABLE IF NOT EXISTS policy_entity_coverage_types_aud (
  policy_entity_id BIGINT,
  coverage_types VARCHAR(255),
  rev INTEGER NOT NULL,
  revtype SMALLINT,
  PRIMARY KEY(policy_entity_id, coverage_types, rev)
);