CREATE TABLE document_status_tracker (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    document_type VARCHAR(255) NOT NULL,
    document_gate VARCHAR(255) NOT NULL,
    required_version INT NOT NULL,
    uploaded_version INT NOT NULL,
    last_uploaded_at TIMESTAMP NULL,
    last_uploaded_file_id UUID NULL,
    CONSTRAINT fk_document_status_tracker_application FOREIGN KEY (application_id)
        REFERENCES application(id)
);

CREATE INDEX idx_document_status_tracker_application_id ON document_status_tracker(application_id);