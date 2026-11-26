set referential_integrity false;

truncate table idempotent_processing;
truncate table shedlock;
truncate table deferred_message;
truncate table business_partner;
truncate table document_status_tracker;
truncate table application_status_history;
truncate table application;
truncate table registration_reference;

set referential_integrity true;


