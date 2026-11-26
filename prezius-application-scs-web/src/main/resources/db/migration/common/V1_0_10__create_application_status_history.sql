CREATE TABLE application_status_history (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    status VARCHAR(255) NOT NULL,
    changed_at TIMESTAMP NOT NULL,
    comment TEXT NULL,
    CONSTRAINT fk_application_status_history_application FOREIGN KEY (application_id)
        REFERENCES application(id)
);

