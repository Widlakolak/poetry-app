package com.poetryapp.backend.media;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class CatalogImportLock {

    private final JdbcTemplate jdbc;

    CatalogImportLock(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void acquire() {
        jdbc.queryForObject("SELECT id FROM catalog_import_lock WHERE id = 1 FOR UPDATE", Integer.class);
    }
}
