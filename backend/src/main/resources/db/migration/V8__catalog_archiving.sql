ALTER TABLE media_item DROP CONSTRAINT chk_media_publication_status;
ALTER TABLE media_item ADD CONSTRAINT chk_media_publication_status
    CHECK (publication_status IN ('PROCESSING', 'PUBLISHED', 'ERROR', 'ARCHIVED'));

-- Lock one row to serialize catalog writes across maintenance containers.
CREATE TABLE catalog_import_lock (
    id INTEGER PRIMARY KEY CHECK (id = 1)
);
INSERT INTO catalog_import_lock (id) VALUES (1);
