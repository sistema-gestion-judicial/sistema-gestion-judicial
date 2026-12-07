-- Which document each file is: the professional license or the certification.
-- Files uploaded before this change keep a NULL kind and are shown as other documents.
ALTER TABLE expert_documents ADD COLUMN kind VARCHAR(20) NULL AFTER expert_id;
