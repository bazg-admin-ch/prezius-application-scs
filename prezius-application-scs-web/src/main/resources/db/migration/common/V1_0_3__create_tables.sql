-- Create application table (types compatible across PostgreSQL and H2)
CREATE TABLE IF NOT EXISTS application (
    id UUID PRIMARY KEY,
    registration_detail_type VARCHAR NOT NULL,
    status VARCHAR NOT NULL,
    application_number_sequence BIGINT,
    created_at TIMESTAMP NOT NULL,
    modified_at TIMESTAMP NOT NULL,
    business_partner_id VARCHAR NOT NULL,
    CONSTRAINT fk_application_business_partner FOREIGN KEY (business_partner_id) REFERENCES business_partner (id)
);

CREATE UNIQUE INDEX ux_application_application_number_sequence ON application (application_number_sequence);
CREATE INDEX idx_application_bp_id ON application (business_partner_id);

CREATE TABLE registration_reference (
    registration_id UUID PRIMARY KEY,
    business_id VARCHAR NOT NULL,
    registration_detail_type VARCHAR NOT NULL,
    applied_on DATE NOT NULL,
    registered_on DATE NOT NULL,
    expires_on DATE NOT NULL,
    deleted_on DATE,
    created_at TIMESTAMP NOT NULL,
    modified_at TIMESTAMP NOT NULL,
    business_partner_id VARCHAR NOT NULL,
    CONSTRAINT fk_registration_reference_business_partner FOREIGN KEY (business_partner_id) REFERENCES business_partner (id)
);

CREATE INDEX idx_registration_reference_bp_id ON registration_reference (business_partner_id);
