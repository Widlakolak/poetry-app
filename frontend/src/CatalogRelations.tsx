import { Fragment, type ReactNode } from "react";
import { BookOpen, Film, Music2, Play } from "lucide-react";
import { creatorSlug, recordingPath, type CreatorLink, type MediaRecord, type MediaRelations, type WorkLink } from "./catalogApi";

export function CreatorBiography({ biography, children }: { biography: string | null; children?: ReactNode }) {
  return (
    <section className="editorial-panel">
      <h2>Życie i twórczość</h2>
      <p className="catalog-text">{biography?.trim() || "Biografia tego twórcy nie została jeszcze opublikowana."}</p>
      {children}
    </section>
  );
}

export function CreatorLinks({ creators, role }: { creators: CreatorLink[]; role: "poet" | "artist" }) {
  return creators.map((creator, index) => {
    const slug = creatorSlug(creator.displayName);
    const canLink = slug && (role === "poet" || slug !== "nieznany");
    return (
      <Fragment key={creator.id}>
        {index > 0 ? ", " : null}
        {canLink ? (
          <a className="catalog-text-link" href={(role === "poet" ? "/poeci/" : "/artysci/") + slug}>
            {creator.displayName}
          </a>
        ) : creator.displayName}
      </Fragment>
    );
  });
}

function WorkLinks({ works }: { works: WorkLink[] }) {
  return works.map((work, index) => (
    <Fragment key={work.id}>
      {index > 0 ? ", " : null}
      <a className="catalog-text-link" href={"/utwory/" + encodeURIComponent(work.slug)}>{work.title}</a>
    </Fragment>
  ));
}

function PerformerNames({ performers }: { performers: CreatorLink[] }) {
  return performers.length > 0 ? <CreatorLinks creators={performers} role="artist" /> : "Nie podano wykonawcy.";
}

export function RecordingRelations({ relations }: { relations: MediaRelations }) {
  const { authors, performers, works } = relations;
  return (
    <dl className="catalog-recording-meta">
      {authors.length > 0 ? (
        <div><dt>{authors.length === 1 ? "Autor" : "Autorzy"}</dt><dd><CreatorLinks creators={authors} role="poet" /></dd></div>
      ) : null}
      <div>
        <dt>{performers.length > 1 ? "Wykonawcy" : "Wykonawca"}</dt>
        <dd><PerformerNames performers={performers} /></dd>
      </div>
      {works.length > 0 ? (
        <div><dt>{works.length === 1 ? "Utwór" : "Utwory"}</dt><dd><WorkLinks works={works} /></dd></div>
      ) : null}
    </dl>
  );
}

export function recordingType(recording: MediaRecord): string {
  if (recording.mediaType === "VIDEO") return recording.sourceType === "YOUTUBE" ? "Wideo (YouTube)" : "Wideo";
  return recording.mediaType === "AUDIO" ? "Audio" : "Nagranie";
}

function formatDuration(durationMs: number): string {
  const seconds = Math.floor(durationMs / 1000);
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor(seconds / 60) % 60;
  const prefix = hours > 0 ? hours + ":" + String(minutes).padStart(2, "0") : String(minutes);
  return prefix + ":" + String(seconds % 60).padStart(2, "0");
}

export function CatalogRecordingList({
  recordings,
  show,
}: {
  recordings: MediaRecord[];
  show: "works" | "performers";
}) {
  return (
    <ul className="editorial-work-list catalog-recordings">
      {recordings.map((recording) => {
        const { authors = [], performers = [], works = [] } = recording.relations ?? {};
        const Icon = recording.mediaType === "VIDEO" ? Film : Music2;
        return (
          <li className="editorial-work-link catalog-recording" key={recording.id}>
            <span className="editorial-work-icon"><Icon size={20} aria-hidden="true" /></span>
            <div className="catalog-recording-body">
              <strong>{recording.title}</strong>
              {show === "works" ? (
                <small>
                  {authors.length > 1 ? "Autorzy" : "Autor"}: {authors.length > 0
                    ? <CreatorLinks creators={authors} role="poet" />
                    : "Nie podano autora."}
                </small>
              ) : null}
              {show === "performers" ? (
                <small>{performers.length > 1 ? "Wykonawcy" : "Wykonawca"}: <PerformerNames performers={performers} /></small>
              ) : null}
              <small>
                {recordingType(recording)}
                {recording.durationMs !== null ? " · " + formatDuration(recording.durationMs) : null}
              </small>
              <div className="catalog-recording-actions">
                <a className="editorial-library-link" href={recordingPath(recording)}
                  aria-label={`Odtwórz nagranie: ${recording.title}${show === "performers" && performers.length > 0
                    ? " - " + performers.map((performer) => performer.displayName).join(", ") : ""}`}>
                  <Play size={16} aria-hidden="true" /> Odtwórz nagranie
                </a>
                {show === "works" ? works.map((work) => (
                  <a className="catalog-text-link" href={"/utwory/" + encodeURIComponent(work.slug)}
                    key={work.id} aria-label={"O utworze: " + work.title}>
                    <BookOpen size={15} aria-hidden="true" />
                    <span>{works.length === 1 ? "O utworze" : "O utworze: " + work.title}</span>
                  </a>
                )) : null}
              </div>
            </div>
          </li>
        );
      })}
    </ul>
  );
}
