import { expect, test } from "@playwright/test";

const shakespeare = { id: "poet-a", displayName: "William Shakespeare", biography: " \n " };
const bialoszewski = { id: "poet-b", displayName: "Miron Białoszewski", biography: "Biogram testowy z katalogu." };
const nowicki = { id: "artist-a", displayName: "Janusz R. Nowicki", biography: "" };
const maria = { id: "artist-b", displayName: "Maria Peszek", biography: null };
const jan = { id: "artist-c", displayName: "Jan Peszek", biography: null };
const unknown = { id: "artist-d", displayName: "Nieznany", biography: null };
const makbetWork = { id: "work-a", slug: "makbet-fragmenty", title: "Makbet (fragmenty)" };
const odczepicWork = { id: "work-b", slug: "odczepic-sie", title: "Odczepić się" };

function recording(id, slug, title, { authors = [], performers = [], works = [],
  mediaType = "VIDEO", sourceType = "LOCAL_FILE", sourceUrl = null, durationMs = null } = {}) {
  return { id, slug, title, mediaType, sourceType, sourceUrl, durationMs, relations: { authors, performers, works } };
}

const makbet = recording("e50069fa-a6ae-4605-9680-17a6cf0883f4", "makbet-fragmenty", makbetWork.title, {
  authors: [shakespeare], performers: [nowicki], works: [makbetWork], durationMs: 125000,
});
const makbetAlternative = recording("e50069fa-a6ae-4605-9680-17a6cf0883f5", "makbet-fragmenty-jan-peszek", makbetWork.title, {
  authors: [shakespeare], performers: [jan], works: [makbetWork],
});
const soundPlay = recording("993b3ba6-0e47-42b4-a14f-91e0b22489b5", "nie-glaskalo-nas-zycie-po-glowie",
  "Nie głaskało nas życie po głowie", { performers: [maria, jan] });
const odczepic = recording("70000000-0000-4000-8000-000000000001", "odczepic-sie", odczepicWork.title, {
  authors: [bialoszewski], works: [odczepicWork], mediaType: "AUDIO",
});
const unknownPerformer = recording("70000000-0000-4000-8000-000000000002", "dzwiek-testowy", "Dźwięk testowy", {
  performers: [unknown], mediaType: "AUDIO",
});
const youtube = recording("70000000-0000-4000-8000-000000000003", "wideo-testowe", "Wideo testowe", {
  sourceType: "YOUTUBE", sourceUrl: "https://www.youtube.com/watch?v=PLNsPhKlucY",
});

const recordings = [makbet, makbetAlternative, soundPlay, odczepic, unknownPerformer, youtube];
const works = [
  { ...makbetWork, authorId: shakespeare.id, authorName: shakespeare.displayName, summary: " \n ",
    recordings: [makbet, makbetAlternative] },
  { ...odczepicWork, authorId: bialoszewski.id, authorName: bialoszewski.displayName, summary: "Opis testowy z katalogu.",
    recordings: [odczepic] },
];
const biographyFallback = "Biografia tego twórcy nie została jeszcze opublikowana.";

function pagePayload(content) {
  return { content, page: 0, totalPages: content.length ? 1 : 0, totalElements: content.length };
}

function track(id, languageCode, text) {
  return { mediaId: id, languageCode, status: "VERIFIED", startOffsetMs: 0, fullText: text,
    segments: [{ sequenceNumber: 0, text, startMs: 0, endMs: 3000 }] };
}

test.beforeEach(async ({ page }) => {
  await page.route("**/api/v1/**", async (route) => {
    const url = new URL(route.request().url());
    const path = url.pathname.replace("/api/v1/", "");
    if (path === "creators") {
      const artists = [nowicki, maria, jan, unknown];
      return route.fulfill({ json: pagePayload(url.searchParams.get("role") === "POET"
        ? [shakespeare, bialoszewski] : artists) });
    }
    const artist = /^creators\/([^/]+)\/media$/.exec(path);
    if (artist) {
      return route.fulfill({ json: pagePayload(recordings.filter((item) =>
        item.relations.performers.some((person) => person.id === artist[1]))) });
    }
    if (path === "works") return route.fulfill({ json: pagePayload(works) });
    if (path === "media") return route.fulfill({ json: pagePayload(recordings) });
    if (path.startsWith("works/")) {
      const work = works.find((item) => item.slug === path.slice("works/".length));
      return work ? route.fulfill({ json: work }) : route.fulfill({ status: 404 });
    }
    if (path.startsWith("media/")) {
      const [, id, endpoint] = path.split("/");
      const item = id === "by-slug" ? recordings.find((item) => item.slug === endpoint)
        : recordings.find((item) => item.id === id);
      if (!item) return route.fulfill({ status: 404 });
      if (endpoint === "relations") return route.fulfill({ json: item.relations });
      if (endpoint === "transcripts") {
        return route.fulfill({ json: item.id === odczepic.id || item.id === youtube.id
          ? [track(item.id, "pl", "Próbny wers PL"), track(item.id, "en", "Sample EN line")] : [] });
      }
      if (endpoint === "stream") return route.fulfill({ status: 204 });
      return route.fulfill({ json: item });
    }
    return route.fulfill({ status: 404 });
  });
});

test("opens a specific interpretation from the artist, work and poet at 320 px", async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 800 });
  await page.goto("/artysci/janusz-r-nowicki");
  await expect(page.getByRole("heading", { name: "Janusz R. Nowicki" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Życie i twórczość" })).toBeVisible();
  await expect(page.getByText(biographyFallback)).toBeVisible();
  await expect(page.getByText("Wideo · 2:05")).toBeVisible();
  const play = page.getByRole("link", { name: /^Odtwórz nagranie: Makbet/ });
  await expect(play).toHaveAttribute("href", "/nagrania/makbet-fragmenty");
  await expect(page.getByRole("link", { name: "William Shakespeare" })).toHaveAttribute("href", "/poeci/william-shakespeare");
  expect(await page.locator("a a, a button").count()).toBe(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320);
  await play.focus();
  await expect(play).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL("/nagrania/makbet-fragmenty");
  await expect(page.locator("video")).toHaveJSProperty("paused", true);
  await expect(page.locator("video")).toHaveAttribute("src", "/api/v1/media/" + makbet.id + "/stream");
  await expect(page.getByRole("link", { name: "Janusz R. Nowicki" })).toHaveAttribute("href", "/artysci/janusz-r-nowicki");
  await page.getByRole("link", { name: "Janusz R. Nowicki" }).click();
  await page.getByRole("link", { name: "O utworze: Makbet (fragmenty)" }).click();
  await expect(page).toHaveURL("/utwory/makbet-fragmenty");
  await expect(page.getByRole("heading", { name: "O utworze" })).toBeVisible();
  await expect(page.getByText("Opis tego utworu nie został jeszcze opublikowany.")).toBeVisible();
  await expect(page.getByRole("link", { name: /^Odtwórz nagranie/ })).toHaveCount(2);
  await page.getByRole("link", { name: "William Shakespeare" }).click();
  await expect(page).toHaveURL("/poeci/william-shakespeare");
  await expect(page.getByText(biographyFallback)).toBeVisible();
  await expect(page.getByRole("link", { name: "Makbet (fragmenty)", exact: true })).toHaveAttribute("href", "/utwory/makbet-fragmenty");
  await page.getByRole("link", { name: /^Odtwórz nagranie: Makbet.*Jan Peszek$/ }).click();
  await expect(page).toHaveURL("/nagrania/makbet-fragmenty-jan-peszek");
  await page.getByRole("link", { name: "William Shakespeare" }).click();
  await expect(page).toHaveURL("/poeci/william-shakespeare");
});

test("redirects an old UUID, preserves history and hides missing or archived recordings", async ({ page }) => {
  await page.goto("/artysci/janusz-r-nowicki");
  await page.goto("/nagrania/" + soundPlay.id + "?zrodlo=test#player");
  await expect(page).toHaveURL("/nagrania/nie-glaskalo-nas-zycie-po-glowie?zrodlo=test#player");
  await expect(page.getByRole("link", { name: "Maria Peszek" })).toHaveAttribute("href", "/artysci/maria-peszek");
  await expect(page.getByRole("link", { name: "Jan Peszek" })).toHaveAttribute("href", "/artysci/jan-peszek");
  await page.reload();
  await expect(page.getByRole("heading", { name: soundPlay.title })).toBeVisible();
  await page.goBack();
  await expect(page).toHaveURL("/artysci/janusz-r-nowicki");
  await page.goForward();
  await expect(page).toHaveURL("/nagrania/nie-glaskalo-nas-zycie-po-glowie?zrodlo=test#player");

  await page.goto("/nagrania/wycofane-nagranie");
  await expect(page.getByRole("heading", { name: "Nie znaleziono nagrania." })).toBeVisible();
  await page.goto("/nagrania/70000000-0000-4000-8000-000000000099");
  await expect(page.getByRole("heading", { name: "Nie znaleziono nagrania." })).toBeVisible();
});

test("keeps editorial content and shows published API biography and description", async ({ page }) => {
  await page.goto("/poeci/miron-bialoszewski");
  await expect(page.getByText(bialoszewski.biography)).toBeVisible();
  await expect(page.getByRole("heading", { name: "Źródła i dalsza lektura" })).toBeVisible();
  await page.getByRole("link", { name: "Odczepić się", exact: true }).click();
  await expect(page.getByText(works[1].summary)).toHaveCount(1);
  await expect(page.getByRole("heading", { name: "Kontekst literacki" })).toBeVisible();
  await expect(page.getByText(/Ścieżka 2 z 75/)).toBeVisible();
  await expect(page.getByRole("link", { name: /Culture.pl/ })).toBeVisible();
  await expect(page.getByText("Nie podano wykonawcy.")).toBeVisible();
});

test("shows unknown performer without a link and keeps the player available if relations fail", async ({ page }) => {
  await page.goto("/nagrania/dzwiek-testowy");
  await expect(page.getByText("Nieznany", { exact: true })).toBeVisible();
  await expect(page.getByRole("link", { name: "Nieznany" })).toHaveCount(0);
  await page.route("**/api/v1/media/*/relations", (route) => route.fulfill({ status: 503 }));
  await page.goto("/nagrania/odczepic-sie");
  await expect(page.locator("audio")).toHaveAttribute("src", "/api/v1/media/" + odczepic.id + "/stream");
  await expect(page.getByText("Nie udało się wczytać informacji o twórcach i utworach.")).toBeVisible();
  await expect(page.getByText("Próbny wers PL")).toBeVisible();
  await page.getByRole("button", { name: "English" }).click();
  await expect(page.getByText("Sample EN line")).toBeVisible();
  await expect(page.getByRole("button", { name: "English" })).toHaveAttribute("aria-pressed", "true");
  await page.getByRole("button", { name: "Wyłącz napisy" }).click();
  await expect(page.getByText("Sample EN line")).toHaveCount(0);
});

test("uses the existing YouTube iframe and aligns captions with the IFrame API time", async ({ page }) => {
  await page.route("https://www.youtube-nocookie.com/embed/**", (route) => route.fulfill({ body: "Test iframe" }));
  await page.route("https://www.youtube.com/iframe_api", (route) => route.fulfill({
    contentType: "application/javascript",
    body: "window.YT = {Player: class {constructor(_, options) {options.events.onReady();} getCurrentTime() {return 1;} getDuration() {return 3;} destroy() {}}};",
  }));
  await page.goto("/nagrania/wideo-testowe");
  await expect(page.locator("iframe")).toHaveAttribute("src", /^https:\/\/www\.youtube-nocookie\.com\/embed\/PLNsPhKlucY\?enablejsapi=1/);
  await expect(page.getByRole("link", { name: "Obejrzyj w YouTube" })).toHaveAttribute("href", youtube.sourceUrl);
  await expect(page.getByText("Próbny wers PL")).toHaveAttribute("aria-current", "true");
  await page.getByRole("button", { name: "English" }).click();
  await expect(page.getByText("Sample EN line")).toHaveAttribute("aria-current", "true");
});

test("links to recording slugs from the home rail, Library and Search", async ({ page }) => {
  await page.goto("/");
  await expect(page.locator('a[href="/nagrania/makbet-fragmenty"]')).toBeVisible();
  await page.goto("/biblioteka");
  await expect(page.locator('a[href="/nagrania/makbet-fragmenty"]')).toBeVisible();
  await page.goto("/szukaj");
  await page.getByRole("searchbox").fill("Makbet");
  await expect(page.locator('a[href="/nagrania/makbet-fragmenty-jan-peszek"]')).toBeVisible();
});
