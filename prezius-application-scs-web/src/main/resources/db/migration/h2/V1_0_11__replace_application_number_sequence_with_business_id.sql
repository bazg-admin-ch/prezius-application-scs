-- Add business_id and invoice_document_link columns to application table
ALTER TABLE application
    ADD COLUMN business_id VARCHAR(255);

ALTER TABLE application
    ADD COLUMN invoice_document_link VARCHAR(1024);

-- Generate business_id for all existing applications
UPDATE application
SET business_id =
    CONCAT(
        FORMATDATETIME(created_at, 'yyMMdd'),
        '-PMAP-00-',
        LPAD(CAST(CAST(RAND() * 1000000 AS INT) AS VARCHAR), 6, '0')
    )
WHERE business_id IS NULL;

-- Make business_id not null and unique
ALTER TABLE application
    ALTER COLUMN business_id SET NOT NULL;

CREATE UNIQUE INDEX ux_application_business_id ON application (business_id);

-- Drop old application_number_sequence column and index
DROP INDEX IF EXISTS ux_application_application_number_sequence;

ALTER TABLE application
    DROP COLUMN IF EXISTS application_number_sequence;

-- Drop the sequence used for application_number_sequence
DROP SEQUENCE IF EXISTS app_number_seq;
