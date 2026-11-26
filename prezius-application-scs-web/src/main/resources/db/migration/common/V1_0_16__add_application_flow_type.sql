ALTER TABLE application ADD COLUMN application_flow_type VARCHAR(20);

UPDATE application
SET application_flow_type = CASE
    WHEN application_type = 'DELETION' THEN 'DELETION'
    WHEN application_type = 'RENEWAL' THEN 'SHORT'
    ELSE 'FULL'
END;

ALTER TABLE application ALTER COLUMN application_flow_type SET NOT NULL;
