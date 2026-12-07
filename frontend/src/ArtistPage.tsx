import { useEffect, useState } from "react";
import { ArrowLeft, UsersRound } from "lucide-react";
import { CatalogRecordingList, CreatorBiography } from "./CatalogRelations";
import CreatorPortrait from "./CreatorPortrait";
import {
  creatorSlug,
  fetchArtistRecordings,
  fetchArtists,
  type CreatorRecord,
  type MediaRecord,
} from "./catalogApi";

type ArtistDetails = {
  artist: CreatorRecord;
  recordings: MediaRecord[];
};

export default function ArtistPage({ slug }: { slug: string }) {
  const [details, setDetails] = useState<ArtistDetails | null | undefined>(undefined);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    const controller = new AbortController();

    async function loadArtist() {
      try {
        const artists = await fetchArtists(controller.signal);
        const artist = artists.find((entry) => creatorSlug(entry.displayName) === slug);
        if (!artist) {
          if (!controller.signal.aborted) setDetails(null);
          return;
        }

        const recordings = await fetchArtistRecordings(artist.id, controller.signal);
        if (!controller.signal.aborted) {
          setDetails({ artist, recordings });
        }
      } catch {
        if (!controller.signal.aborted) setFailed(true);
      }
    }

    void loadArtist();
    return () => controller.abort();
  }, [slug]);

  if (failed) {
    return (
      <main className="home-content editorial-content">
        <div className="library-feedback" role="alert">
          <p>Nie udało się wczytać katalogu artystów.</p>
          <button className="library-action" type="button" onClick={() => window.location.reload()}>
            Spróbuj ponownie
          </button>
        </div>
      </main>
    );
  }

  if (details === undefined) {
    return (
      <main className="home-content editorial-content">
        <p className="library-feedback" role="status">Wczytywanie profilu artysty…</p>
      </main>
    );
  }

  if (details === null) {
    return (
      <main className="home-content editorial-content">
        <header className="editorial-hero">
          <p className="eyebrow">ARTYŚCI</p>
          <h1>Nie znaleziono artysty</h1>
          <p className="editorial-lead">Brak tego wykonawcy w opublikowanym katalogu.</p>
        </header>
        <a className="editorial-library-link" href="/">Wróć do strony głównej</a>
      </main>
    );
  }

  const { artist, recordings } = details;

  return (
    <main className="home-content editorial-content">
      <a className="editorial-back" href="/">
        <ArrowLeft size={16} aria-hidden="true" /> Ekran główny
      </a>
      <header className="editorial-hero creator-profile">
        <CreatorPortrait url={artist.portraitUrl} icon={UsersRound} />
        <div>
          <p className="eyebrow">ARTYŚCI</p>
          <h1>{artist.displayName}</h1>
        </div>
      </header>

      <CreatorBiography biography={artist.biography} />

      <section className="editorial-panel" aria-labelledby="artist-recordings">
        <h2 id="artist-recordings">Interpretacje w Poetry App</h2>
        {recordings.length > 0 ? (
          <CatalogRecordingList recordings={recordings} show="works" />
        ) : (
          <p>Brak opublikowanych nagrań przypisanych temu wykonawcy.</p>
        )}
      </section>
    </main>
  );
}
