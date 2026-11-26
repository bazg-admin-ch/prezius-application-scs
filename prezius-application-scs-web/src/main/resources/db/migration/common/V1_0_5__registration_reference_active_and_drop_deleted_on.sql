ALTER TABLE registration_reference ADD COLUMN active BOOLEAN DEFAULT TRUE NOT NULL;
ALTER TABLE registration_reference DROP COLUMN deleted_on;
