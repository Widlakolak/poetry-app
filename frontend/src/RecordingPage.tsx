import { useEffect, useMemo, useRef, useState } from "react";
import { ArrowLeft, Captions, CaptionsOff, Music2 } from "lucide-react";
import { fetchMediaRelations, fetchRecording, fetchTranscripts, recordingPath, type MediaRecord, type MediaRelations, type TranscriptRecord } from "./catalogApi";
import { RecordingRelations, recordingType } from "./CatalogRelations";
import { playbackSource } from "./playbackSource";
import TimedYouTubeEmbed from "./TimedYouTubeEmbed";

function activeLineAt(
  transcript: TranscriptRecord,
  currentMs: number,
  durationMs: number,
): number {
  const segments = transcript.segments;
  if (segments.length === 0 || durationMs <= 0) return -1;

  const preciselyTimed = segments.every((segment) =>
    segment.startMs !== null && segment.endMs !== null);
  if (preciselyTimed) {
    for (let i = segments.length - 1; i >= 0; i--) {
      const segment = segments[i];
      if (segment.startMs !== null && segment.endMs !== null
          && currentMs >= segment.startMs && currentMs < segment.endMs) return i;
    }
    return -1;
  }

  // PoetryStream exported order and initial offset, but no per-line times.
  // Show an explicitly labeled approximate progression, never claim precise cues.
  const start = transcript.startOffsetMs;
  if (durationMs <= start || currentMs < start) return -1;
  const portion = Math.min(0.999999, Math.max(0, (currentMs - start) / (durationMs - start)));
  return Math.min(segments.length - 1, Math.floor(portion * segments.length));
}

function SynchronizedText({
  transcript,
  currentMs,
  durationMs,
}: {
  transcript: TranscriptRecord;
  currentMs: number;
  durationMs: number;
}) {
  const listRef = useRef<HTMLDivElement>(null);
  const activeLine = useMemo(
    () => activeLineAt(transcript, currentMs, durationMs),
    [transcript, currentMs, durationMs],
  );
  const isPreciselyTimed = transcript.segments.length > 0 && transcript.segments.every(
    (part) => part.startMs !== null && part.endMs !== null,
  );

  useEffect(() => {
    if (activeLine < 0) return;
    const container = listRef.current;
    const element = container?.querySelector<HTMLElement>('[data-line="' + activeLine + '"]');
    if (!container || !element) return;

    const center = element.offsetTop - container.offsetTop
      - container.clientHeight / 2 + element.clientHeight / 2;
    container.scrollTo({
      top: Math.max(0, center),
      behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "instant" : "smooth",
    });
  }, [activeLine, transcript]);

  const lines = transcript.segments.length > 0
    ? transcript.segments.map((segment) => segment.text)
    : (transcript.fullText ?? "").split(/\r?\n/).filter(Boolean);

  return (
    <section className="transcript-section" aria-label="Tekst nagrania" lang={transcript.languageCode ?? undefined}>
      <h2>{transcript.languageCode === "en" ? "Poem text" : "Tekst wiersza"}</h2>
      {transcript.translatorName ? <p className="transcript-note">Tłum. {transcript.translatorName}</p> : null}
      <p className="transcript-note">
        {durationMs <= 0 || transcript.segments.length === 0
          ? "Tekst do czytania - synchronizacja nie jest obecnie dostępna."
          : isPreciselyTimed
          ? (transcript.status === "VERIFIED"
              ? "Zweryfikowane znaczniki czasu"
              : "Znaczniki czasu - transkrypcja robocza")
          : "Synchronizacja orientacyjna - oryginalne nagranie nie ma dokładnych znaczników czasu."}
      </p>
      <div ref={listRef} className="transcript-lines" aria-live="off">
        {lines.map((text, index) => (
          <p
            key={index}
            data-line={index}
            className={"transcript-line" + (index === activeLine ? " transcript-line-active" : "")}
            aria-current={index === activeLine ? "true" : undefined}
          >
            {text}
          </p>
        ))}
      </div>
    </section>
  );
}

export default function RecordingPage({ address }: { address: string }) {
  const [media, setMedia] = useState<MediaRecord | null>(null);
  const [transcripts, setTranscripts] = useState<TranscriptRecord[]>([]);
  const [relations, setRelations] = useState<MediaRelations | null>(null);
  const [relationsError, setRelationsError] = useState(false);
  const [status, setStatus] = useState<"loading" | "ready" | "not-found" | "error">("loading");
  const [retry, setRetry] = useState(0);
  const [showCaptions, setShowCaptions] = useState(true);
  const [language, setLanguage] = useState<"pl" | "en">("pl");
  const [captionRetry, setCaptionRetry] = useState(0);
  const [captionStatus, setCaptionStatus] = useState<"loading" | "ready" | "error">("loading");
  const [currentMs, setCurrentMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);
  const [playError, setPlayError] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    setStatus("loading");
    setMedia(null);
    setPlayError(false);
    setCurrentMs(0);
    setDurationMs(0);

    void fetchRecording(address, controller.signal).then((recording) => {
      if (controller.signal.aborted) return;
      if (!recording) {
        setStatus("not-found");
        return;
      }
      if (recording.slug !== address) {
        window.location.replace(recordingPath(recording) + window.location.search + window.location.hash);
        return;
      }
      setMedia(recording);
      setStatus("ready");
    }).catch(() => {
      if (!controller.signal.aborted) setStatus("error");
    });
    return () => controller.abort();
  }, [address, retry]);

  const mediaId = media?.id;

  useEffect(() => {
    if (!mediaId) return;
    const controller = new AbortController();
    setCaptionStatus("loading");
    void fetchTranscripts(mediaId, controller.signal).then((tracks) => {
      if (controller.signal.aborted) return;
      setTranscripts(tracks);
      setLanguage(tracks.some((track) => track.languageCode === "pl") ? "pl" : "en");
      setCaptionStatus("ready");
    }).catch(() => {
      if (!controller.signal.aborted) setCaptionStatus("error");
    });
    return () => controller.abort();
  }, [mediaId, captionRetry]);

  useEffect(() => {
    if (!mediaId) return;
    const controller = new AbortController();
    void fetchMediaRelations(mediaId, controller.signal).then((links) => {
      if (!controller.signal.aborted) setRelations(links);
    }).catch(() => {
      if (!controller.signal.aborted) setRelationsError(true);
    });
    return () => controller.abort();
  }, [mediaId]);

  if (status === "loading") return <main className="home-content editorial-content" role="status">Wczytywanie nagrania…</main>;
  if (status === "not-found") return <main className="home-content editorial-content"><h1>Nie znaleziono nagrania.</h1><a href="/biblioteka">Biblioteka</a></main>;
  if (status === "error" || !media) {
    return (
      <main className="home-content editorial-content">
        <p role="alert">Nie udało się wczytać nagrania.</p>
        <button className="library-action" onClick={() => setRetry((value) => value + 1)}>Spróbuj ponownie</button>
      </main>
    );
  }

  const source = playbackSource(media);
  const tracks = transcripts.filter((track) => track.status !== "NOT_AVAILABLE"
    && Boolean(track.fullText || track.segments.length));
  const selectedTranscript = tracks.find((track) => track.languageCode === language)
    ?? tracks.find((track) => track.languageCode !== "pl" && track.languageCode !== "en");
  const captionsAvailable = selectedTranscript !== undefined;
  const hasLanguage = (code: string) => tracks.some((track) => track.languageCode === code);

  const mediaControls = source?.kind === "audio" ? (
    <audio
      key={media.id}
      controls
      controlsList="nodownload"
      preload="metadata"
      src={source.src}
      aria-label={"Odtwarzanie: " + media.title}
      onTimeUpdate={(event) => setCurrentMs(Math.floor(event.currentTarget.currentTime * 1000))}
      onSeeked={(event) => setCurrentMs(Math.floor(event.currentTarget.currentTime * 1000))}
      onLoadedMetadata={(event) => setDurationMs(
        Number.isFinite(event.currentTarget.duration) ? Math.floor(event.currentTarget.duration * 1000) : 0)}
      onDurationChange={(event) => setDurationMs(
        Number.isFinite(event.currentTarget.duration) ? Math.floor(event.currentTarget.duration * 1000) : 0)}
      onError={() => setPlayError(true)}
    >
      Twoja przeglądarka nie obsługuje nagrań audio.
    </audio>
  ) : source?.kind === "video" ? (
    <video
      key={media.id}
      controls
      controlsList="nodownload"
      playsInline
      preload="metadata"
      src={source.src}
      aria-label={"Odtwarzanie: " + media.title}
      onTimeUpdate={(event) => setCurrentMs(Math.floor(event.currentTarget.currentTime * 1000))}
      onSeeked={(event) => setCurrentMs(Math.floor(event.currentTarget.currentTime * 1000))}
      onLoadedMetadata={(event) => setDurationMs(
        Number.isFinite(event.currentTarget.duration) ? Math.floor(event.currentTarget.duration * 1000) : 0)}
      onDurationChange={(event) => setDurationMs(
        Number.isFinite(event.currentTarget.duration) ? Math.floor(event.currentTarget.duration * 1000) : 0)}
      onError={() => setPlayError(true)}
    >
      Twoja przeglądarka nie obsługuje nagrań wideo.
    </video>
  ) : source?.kind === "youtube" ? (
    <TimedYouTubeEmbed videoId={source.videoId} title={media.title} onTime={setCurrentMs} onDuration={setDurationMs} />
  ) : (
    <p className="library-unavailable">To nagranie nie ma obsługiwanego źródła.</p>
  );

  return (
    <main className="home-content editorial-content recording-detail">
      <a className="editorial-back" href="/">
        <ArrowLeft size={17} aria-hidden="true" /> Ekran główny
      </a>
      <header className="editorial-hero">
        <p className="eyebrow">ODKRYWAJ NAGRANIA</p>
        <h1>{media.title}</h1>
        <p className="editorial-meta">{recordingType(media)}</p>
        {relations ? <RecordingRelations relations={relations} /> : null}
        {relationsError ? <p className="editorial-meta">Nie udało się wczytać informacji o twórcach i utworach.</p> : null}
      </header>
      <section className="editorial-panel recording-player-panel" aria-label="Odtwarzacz">
        <div className="recording-player-top">
          <h2><Music2 size={19} aria-hidden="true" /> Odtwarzaj</h2>
          <button
            className="library-action"
            type="button"
            disabled={tracks.length === 0}
            onClick={() => setShowCaptions((value) => !value)}
            aria-pressed={tracks.length > 0 && showCaptions}
          >
            {showCaptions ? <CaptionsOff size={17} aria-hidden="true" /> : <Captions size={17} aria-hidden="true" />}
            {showCaptions ? "Wyłącz napisy" : "Włącz napisy"}
          </button>
        </div>
        <div className="recording-player-media">{mediaControls}</div>
        <div className="caption-language-picker" role="group" aria-label="Język napisów">
          {(["pl", "en"] as const).map((code) => {
            const available = hasLanguage(code);
            const label = code === "pl" ? "Polski" : "English";
            return <button key={code} className="caption-flag" type="button" disabled={!available}
              title={label + (available ? "" : " - napisy niedostępne")}
              aria-label={label + (available ? "" : " - napisy niedostępne")}
              aria-pressed={available && language === code} onClick={() => setLanguage(code)}>
              <LanguageFlag language={code} />
            </button>;
          })}
        </div>
        {playError ? <p className="library-error" role="alert">Nie udało się odtworzyć źródła nagrania.</p> : null}
        {captionStatus === "error" ? <p className="transcript-note" role="alert">Nie udało się wczytać napisów. <button className="library-action" type="button" onClick={() => setCaptionRetry((value) => value + 1)}>Spróbuj ponownie</button></p>
          : captionStatus === "ready" && !captionsAvailable ? <p className="transcript-note">Dla tego nagrania nie ma jeszcze dostępnych napisów.</p> : null}
      </section>
      {captionsAvailable && showCaptions && selectedTranscript ? (
        <SynchronizedText key={selectedTranscript.languageCode ?? "und"} transcript={selectedTranscript} currentMs={currentMs} durationMs={durationMs} />
      ) : null}
    </main>
  );
}

// SVG flags render consistently even on Windows, where flag emoji may be letters.
function LanguageFlag({ language }: { language: "pl" | "en" }) {
  return language === "pl" ? <svg viewBox="0 0 60 36" aria-hidden="true" focusable="false">
    <rect width="60" height="18" fill="#fff" /><rect y="18" width="60" height="18" fill="#dc143c" />
  </svg> : <svg viewBox="0 0 60 36" aria-hidden="true" focusable="false">
    <rect width="60" height="36" fill="#012169" />
    <path d="M0 0L60 36M60 0L0 36" stroke="#fff" strokeWidth="7" />
    <path d="M0 0L60 36M60 0L0 36" stroke="#c8102e" strokeWidth="3" />
    <path d="M30 0V36M0 18H60" stroke="#fff" strokeWidth="12" />
    <path d="M30 0V36M0 18H60" stroke="#c8102e" strokeWidth="7" />
  </svg>;
}
