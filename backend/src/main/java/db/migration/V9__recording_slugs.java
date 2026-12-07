package db.migration;

import java.util.HashSet;
import java.util.Set;

import com.poetryapp.backend.catalog.domain.RecordingSlug;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V9__recording_slugs extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        var connection = context.getConnection();
        try (var schema = connection.createStatement()) {
            schema.execute("ALTER TABLE media_item ADD COLUMN slug VARCHAR(200)");
        }

        Set<String> assigned = new HashSet<>();
        try (var select = connection.createStatement();
             var rows = select.executeQuery("""
                     SELECT media.id, media.title, (
                         SELECT creator.display_name
                         FROM media_credit credit JOIN creator ON creator.id = credit.creator_id
                         WHERE credit.media_item_id = media.id AND credit.credit_role = 'ARTIST'
                           AND LOWER(TRIM(creator.display_name)) <> 'nieznany'
                         ORDER BY creator.display_name, creator.id
                         FETCH FIRST 1 ROW ONLY
                     ) AS performer
                     FROM media_item media
                     ORDER BY CASE WHEN media.publication_status = 'PUBLISHED' THEN 0 ELSE 1 END,
                              media.created_at, media.id
                     """);
             var update = connection.prepareStatement("UPDATE media_item SET slug = ? WHERE id = ?")) {
            while (rows.next()) {
                String slug = RecordingSlug.allocate(rows.getString("title"), rows.getString("performer"),
                        assigned::contains);
                assigned.add(slug);
                update.setString(1, slug);
                update.setObject(2, rows.getObject("id"));
                update.addBatch();
            }
            update.executeBatch();
        }

        try (var schema = connection.createStatement()) {
            schema.execute("ALTER TABLE media_item ALTER COLUMN slug SET NOT NULL");
            schema.execute("ALTER TABLE media_item ADD CONSTRAINT uk_media_item_slug UNIQUE (slug)");
            schema.execute("""
                    ALTER TABLE media_item ADD CONSTRAINT chk_media_item_slug
                    CHECK (REGEXP_LIKE(slug, '^[a-z0-9]+(-[a-z0-9]+)*$')
                        AND NOT REGEXP_LIKE(slug, '^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$'))
                    """);
        }
    }
}
