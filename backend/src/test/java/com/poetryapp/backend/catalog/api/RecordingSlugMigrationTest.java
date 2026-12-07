package com.poetryapp.backend.catalog.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

class RecordingSlugMigrationTest {

    @Test
    void backfillsV8WithStableUniqueSlugsAndKeepsCatalogRelationships() throws Exception {
        String url = "jdbc:h2:mem:poetryapp-v8-upgrade;DB_CLOSE_DELAY=-1";
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var sql = connection.createStatement()) {
            // Keep the H2 session that created the check constraints open for the fixture inserts.
            var config = Flyway.configure().dataSource(new SingleConnectionDataSource(connection, true))
                    .locations("classpath:db/migration", "classpath:db/production");
            config.target("8").load().migrate();
            sql.executeUpdate("""
                    INSERT INTO media_item (id, title, media_type, source_type, storage_key, publication_status,
                                            created_at, published_at)
                    VALUES
                        ('c1000000-0000-4000-8000-000000000001', 'Żółć', 'AUDIO', 'LOCAL_FILE', 'one.mp3',
                            'ARCHIVED', '2020-01-01 00:00:00+00', CURRENT_TIMESTAMP),
                        ('c1000000-0000-4000-8000-000000000002', 'Żółć', 'AUDIO', 'LOCAL_FILE', 'two.mp3',
                            'PUBLISHED', '2020-01-02 00:00:00+00', CURRENT_TIMESTAMP),
                        ('c1000000-0000-4000-8000-000000000003', 'Żółć', 'AUDIO', 'LOCAL_FILE', 'three.mp3',
                            'PUBLISHED', '2020-01-03 00:00:00+00', CURRENT_TIMESTAMP),
                        ('c1000000-0000-4000-8000-000000000004', 'Żółć', 'AUDIO', 'LOCAL_FILE', 'four.mp3',
                            'PUBLISHED', '2020-01-04 00:00:00+00', CURRENT_TIMESTAMP)
                    """);
            sql.executeUpdate("""
                    INSERT INTO creator (id, display_name, biography, portrait_storage_key)
                    VALUES ('c2000000-0000-4000-8000-000000000001', 'Alicja Łącka', 'Biogram', 'preserved.webp')
                    """);
            sql.executeUpdate("""
                    INSERT INTO media_credit (id, media_item_id, creator_id, credit_role)
                    VALUES
                        ('c3000000-0000-4000-8000-000000000001', 'c1000000-0000-4000-8000-000000000003',
                            'c2000000-0000-4000-8000-000000000001', 'ARTIST'),
                        ('c3000000-0000-4000-8000-000000000002', 'c1000000-0000-4000-8000-000000000004',
                            'c2000000-0000-4000-8000-000000000001', 'ARTIST')
                    """);

            assertEquals(1, config.target("9").load().migrate().migrationsExecuted);
            assertEquals(0, config.load().migrate().migrationsExecuted);

            try (var recordings = sql.executeQuery("""
                    SELECT slug FROM media_item WHERE title = 'Żółć' ORDER BY id
                    """)) {
                for (String slug : new String[] {"zolc-2", "zolc", "zolc-alicja-lacka", "zolc-alicja-lacka-2"}) {
                    assertTrue(recordings.next());
                    assertEquals(slug, recordings.getString("slug"));
                }
            }

            sql.executeUpdate("UPDATE media_item SET title = 'Zmieniony tytuł' WHERE slug = 'zolc'");
            assertEquals(1, count(sql, "SELECT count(*) FROM media_item WHERE slug = 'zolc' AND title = 'Zmieniony tytuł'"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("UPDATE media_item SET slug = 'zolc' WHERE slug = 'zolc-2'"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("UPDATE media_item SET slug = 'Żółć' WHERE slug = 'zolc-2'"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("UPDATE media_item SET slug = NULL WHERE slug = 'zolc-2'"));
            assertEquals(12, count(sql, "SELECT count(*) FROM media_credit"));
            assertEquals(5, count(sql, "SELECT count(*) FROM work_recording"));
            assertEquals(5, count(sql, "SELECT count(*) FROM transcript"));
            assertEquals(254, count(sql, "SELECT count(*) FROM transcript_segment"));
            assertEquals(1, count(sql, "SELECT count(*) FROM creator WHERE portrait_storage_key = 'preserved.webp'"));
            assertEquals(1, count(sql, "SELECT count(*) FROM media_item WHERE publication_status = 'ARCHIVED'"));
        }
    }

    private static long count(Statement sql, String query) throws SQLException {
        try (var rows = sql.executeQuery(query)) {
            rows.next();
            return rows.getLong(1);
        }
    }
}
