import type { CharacterSummary, Realm, RecentCharacter } from "./types";

async function getJson<T>(url: string): Promise<T> {
  const res = await fetch(url);
  if (!res.ok) {
    throw new Error(await errorMessage(res));
  }
  return res.json() as Promise<T>;
}

// The backend's error body is JSON with a human-readable "message" field. Show
// that instead of dumping the raw body into the error banner. Anything else
// (proxy HTML, empty body) falls back to a generic line.
async function errorMessage(res: Response): Promise<string> {
  try {
    const body: unknown = await res.json();
    if (
      body &&
      typeof body === "object" &&
      "message" in body &&
      typeof body.message === "string" &&
      body.message
    ) {
      return body.message;
    }
  } catch {
    // Not JSON. Use the fallback below.
  }
  return `Request failed (${res.status} ${res.statusText})`;
}

export const fetchRealms = () => getJson<Realm[]>("api/realms");

export const fetchCharacter = (realmSlug: string, name: string) =>
  getJson<CharacterSummary>(
    `api/characters/${encodeURIComponent(realmSlug)}/${encodeURIComponent(name)}`
  );

export const fetchRecent = () => getJson<RecentCharacter[]>("api/characters/recent");

export async function deleteRecent(realmSlug: string, name: string): Promise<void> {
  const res = await fetch(
    `api/characters/recent/${encodeURIComponent(realmSlug)}/${encodeURIComponent(name)}`,
    { method: "DELETE" }
  );
  if (!res.ok) {
    throw new Error(`Failed to remove ${name}: ${res.status} ${res.statusText}`);
  }
}
