-- PostgreSQL: sequence for application.application_number_sequence (starts at 1000001)
CREATE SEQUENCE IF NOT EXISTS app_number_seq START WITH 1000001 INCREMENT BY 1;

-- Set default and not-null for application_number_sequence
ALTER TABLE application
    ALTER COLUMN application_number_sequence SET DEFAULT nextval('app_number_seq');

ALTER TABLE application
    ALTER COLUMN application_number_sequence SET NOT NULL;
