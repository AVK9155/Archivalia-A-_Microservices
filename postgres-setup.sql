-- ============================================================
--  ARCHIVALIA - PostgreSQL Setup Script
--  Run this ONCE in psql or pgAdmin before starting services
-- ============================================================

-- Create the three databases (one per microservice)
CREATE DATABASE bookdb;
CREATE DATABASE borrowdb;
CREATE DATABASE finedb;

-- (Optional) If you use a dedicated user instead of 'postgres':
-- CREATE USER archivalia WITH PASSWORD 'postgres';
-- GRANT ALL PRIVILEGES ON DATABASE bookdb TO archivalia;
-- GRANT ALL PRIVILEGES ON DATABASE borrowdb TO archivalia;
-- GRANT ALL PRIVILEGES ON DATABASE finedb TO archivalia;

-- Tables are created AUTOMATICALLY by Hibernate (ddl-auto: create)
-- Seed data is inserted from book-service/src/main/resources/data.sql

