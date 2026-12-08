# Poetry App backend

## Stack

- Java 21 and Spring Boot 4.0.2
- Gradle Kotlin DSL with Gradle Wrapper 9.3.0
- Spring Data JPA and Hibernate
- PostgreSQL 17 in production and H2 for local development and integration tests
- Flyway for schema migrations

## Run locally

From `backend/`, start the application with the Gradle Wrapper.

```sh
./gradlew bootRun
```

The default profile listens on port `8080`. Flyway creates the schema in an in-memory H2 database. The catalogue starts empty.

## Run tests

```sh
./gradlew test
```

## Production configuration

The `prod` profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `CORS_ALLOWED_ORIGINS`. Flyway uses `db/migration` and `db/production`, which includes the V5 demonstration data migration.

Docker Compose mounts `incoming/` at `/data/incoming` with read-only access and `media/` at `/data/media` for imported recordings and portraits. `MEDIA_MAX_FILE_SIZE_BYTES` sets the import size limit and defaults to `2147483648` bytes. [QNAP deployment](../README.md#wdrożenie)

## Read-only catalogue API

| GET endpoint | Response |
| --- | --- |
| `/api/v1/media?page=0&size=20` | Page of published recordings |
| `/api/v1/media/{id}` | Published recording by UUID |
| `/api/v1/media/by-slug/{slug}` | Published recording by slug |
| `/api/v1/media/{id}/relations` | Related creators and published works |
| `/api/v1/media/{id}/stream` | Published local MP3 or MP4 stream |
| `/api/v1/media/{id}/transcripts` | Public tracks for a published recording |
| `/api/v1/media/{id}/transcript` | Default public track, with PL preferred before EN |
| `/api/v1/creators?role=POET&page=0&size=20` | Page of poets. Use `role=ARTIST` for performers or omit `role` for the general catalogue. |
| `/api/v1/creators/{id}/portrait` | Available WebP portrait |
| `/api/v1/creators/{id}/media?role=ARTIST` | Page of published recordings for this creator and role |
| `/api/v1/works?page=0&size=20` | Page of published literary works |
| `/api/v1/works/{slug}` | Published work with its author and recordings |

Actuator exposes `GET /actuator/health` and `GET /actuator/info` on the backend. On QNAP, check health from inside the backend container. [Health check and catalogue verification](../docs/MVP_ACCEPTANCE.md#sprawdzenie-backendu-i-katalogu)

## Local media import and streaming

The single-file importer runs when `--app.import.filename` is supplied. Run it in a one-off backend container with `--spring.main.web-application-type=none` and pass the recording title as `--app.import.title`. It validates local MP3 and MP4 files, uses SHA-256 to detect duplicates, copies new files into durable storage and publishes the catalogue entry. [Single-file import procedure](https://github.com/Widlakolak/poetry-app/blob/85710b2449919f608dfdef740a593a31a941deb8/README.md#stage-5-import-one-local-mp4-from-qnap) | [Batch catalogue import](../docs/CATALOG_IMPORT_19_8.md)

`GET /api/v1/media/{id}/stream` returns a `FileSystemResource` for a published local file. Spring MVC serves byte ranges with `206 Partial Content`. The endpoint resolves validated UUID-based `.mp3` and `.mp4` storage keys under the media directory. An unknown recording, an unpublished recording or an unavailable file returns `404`.
