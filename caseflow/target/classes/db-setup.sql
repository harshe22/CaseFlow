-- ============================================================
-- CaseFlow DB Setup Script
-- Run this ONCE before starting the application
-- ============================================================

-- Step 1: Create the database
CREATE DATABASE IF NOT EXISTS caseflow_db;
USE caseflow_db;

-- Step 2: After running the Spring Boot app once (tables auto-created),
-- insert the first ADMIN user directly.
-- Password below is BCrypt hash of: admin123

INSERT INTO users (name, role, email, phone, password, status)
VALUES (
    'Super Admin',
    'ADMIN',
    'admin@caseflow.com',
    '9000000001',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh3y',
    'ACTIVE'
);

-- ============================================================
-- After inserting Admin, use Swagger to create other roles:
--
-- POST /api/auth/login
--   { "email": "admin@caseflow.com", "password": "admin123" }
--   → copy the JWT token
--
-- POST /api/users/create  (with Admin JWT token)
--   Create Judge, Clerk, Lawyer accounts
--
-- POST /api/auth/register  (public - no token needed)
--   Litigant self-registration only
-- ============================================================
