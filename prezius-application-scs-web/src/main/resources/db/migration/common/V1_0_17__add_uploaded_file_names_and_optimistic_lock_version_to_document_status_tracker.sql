ALTER TABLE document_status_tracker ADD COLUMN uploaded_file_names VARCHAR(4000) NULL;
ALTER TABLE document_status_tracker ADD COLUMN optimistic_lock_version BIGINT NOT NULL DEFAULT 0;
