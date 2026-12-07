package com.poetryapp.backend.catalog.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class PoetryStreamSeedMigrationTest {
    private static final String DB_URL = "jdbc:h2:mem:poetryapp-seed-check;DB_CLOSE_DELAY=-1";

    @Test
    void importsSixWorksFiveArchiveRecordingsAndOrderedDraftLines() throws Exception {
        Flyway.configure()
                .dataSource(DB_URL, "sa", "")
                .locations("classpath:db/migration", "classpath:db/production")
                .load()
                .migrate();

        try (Connection connection = DriverManager.getConnection(DB_URL, "sa", "");
             Statement stmt = connection.createStatement()) {
            assertEquals(6, count(stmt, "SELECT count(*) FROM literary_work WHERE is_published = TRUE"));
            assertEquals(5, count(stmt, "SELECT count(*) FROM media_item WHERE source_type = 'EXTERNAL_AUDIO' AND publication_status = 'PUBLISHED'"));
            assertEquals(5, count(stmt, "SELECT count(*) FROM transcript WHERE language_code = 'pl' AND public_visible = TRUE AND verification_status = 'DRAFT'"));
            assertEquals(254, count(stmt, "SELECT count(*) FROM transcript_segment WHERE start_ms IS NULL AND end_ms IS NULL"));
            assertEquals(5, count(stmt, "SELECT count(*) FROM work_recording"));
            assertEquals(10, count(stmt, "SELECT count(*) FROM media_credit"));
            assertEquals(15000, count(stmt, "SELECT start_offset_ms FROM transcript t JOIN media_item m ON m.id = t.media_item_id WHERE m.title = 'Okulary'"));
            assertEquals(1, count(stmt, "SELECT count(*) FROM literary_work WHERE slug = 'the-love-song-of-j-alfred-prufrock'"));
            assertEquals(0, count(stmt, "SELECT count(*) FROM work_recording wr JOIN literary_work w ON w.id = wr.work_id WHERE w.slug = 'the-love-song-of-j-alfred-prufrock'"));
        }
    }

    @Test
    void upgradesExistingCatalogFromV6WithOptionalPortraits() throws Exception {
        String url = "jdbc:h2:mem:poetryapp-v6-upgrade;DB_CLOSE_DELAY=-1";
        var flyway = Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration", "classpath:db/production");
        flyway.target("6").load().migrate();

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("""
                    INSERT INTO creator (id, display_name, biography)
                    VALUES ('867bb177-7abf-457a-b648-0ef6c99b1ea3', 'Twórca sprzed migracji', 'Biogram')
                    """);
            long creators = count(stmt, "SELECT count(*) FROM creator");
            long credits = count(stmt, "SELECT count(*) FROM media_credit");

            assertEquals(1, flyway.target("7").load().migrate().migrationsExecuted);
            assertEquals(creators, count(stmt, "SELECT count(*) FROM creator WHERE portrait_storage_key IS NULL"));
            assertEquals(credits, count(stmt, "SELECT count(*) FROM media_credit"));
            try (ResultSet creator = stmt.executeQuery("""
                    SELECT display_name, biography, portrait_storage_key FROM creator
                    WHERE id = '867bb177-7abf-457a-b648-0ef6c99b1ea3'
                    """)) {
                assertTrue(creator.next());
                assertEquals("Twórca sprzed migracji", creator.getString("display_name"));
                assertEquals("Biogram", creator.getString("biography"));
                assertNull(creator.getString("portrait_storage_key"));
            }
        }
    }

    @Test
    void upgradesV7WithoutChangingRecordingsWorksTextsOrPortraits() throws Exception {
        String url = "jdbc:h2:mem:poetryapp-v7-upgrade;DB_CLOSE_DELAY=-1";
        var config = Flyway.configure().dataSource(url, "sa", "")
                .locations("classpath:db/migration", "classpath:db/production");
        config.target("7").load().migrate();
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("UPDATE creator SET portrait_storage_key = 'preserved.webp' "
                    + "WHERE id = '77771000-0000-4000-8000-000000000008'");
        }
        assertEquals(1, config.target("8").load().migrate().migrationsExecuted);

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement stmt = connection.createStatement()) {
            assertEquals(5, count(stmt, "SELECT count(*) FROM media_item WHERE publication_status = 'PUBLISHED'"));
            assertEquals(0, count(stmt, "SELECT count(*) FROM media_item WHERE publication_status = 'ARCHIVED'"));
            assertEquals(5, count(stmt, "SELECT count(*) FROM work_recording"));
            assertEquals(10, count(stmt, "SELECT count(*) FROM media_credit"));
            assertEquals(5, count(stmt, "SELECT count(*) FROM transcript WHERE public_visible AND verification_status = 'DRAFT'"));
            assertEquals(254, count(stmt, "SELECT count(*) FROM transcript_segment"));
            assertEquals(1, count(stmt, "SELECT count(*) FROM creator WHERE portrait_storage_key = 'preserved.webp'"));
            assertEquals(1, count(stmt, "SELECT count(*) FROM information_schema.check_constraints "
                    + "WHERE constraint_name = 'CHK_MEDIA_PUBLICATION_STATUS' AND check_clause LIKE '%ARCHIVED%'"));
            assertEquals(1, count(stmt, "SELECT count(*) FROM catalog_import_lock WHERE id = 1"));
        }
    }

    private static long count(Statement statement, String sql) throws Exception {
        try (ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }
}
