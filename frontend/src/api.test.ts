import { afterEach, describe, expect, it, vi } from "vitest";
import { fetchCharacter } from "./api";

// The api layer owns URL building and error shaping, so both get pinned here.
describe("fetchCharacter", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("hits the encoded character URL and returns the parsed JSON", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      json: () => Promise.resolve({ name: "Zeuh" }),
    });
    vi.stubGlobal("fetch", fetchMock);

    await expect(fetchCharacter("proudmoore", "Zeuh")).resolves.toEqual({ name: "Zeuh" });
    expect(fetchMock).toHaveBeenCalledWith("api/characters/proudmoore/Zeuh");
  });

  it("throws with status and body text on an error response", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: "Not Found",
      text: () => Promise.resolve("no such character"),
    }));

    await expect(fetchCharacter("proudmoore", "Zeuh")).rejects.toThrow(
      "404 Not Found - no such character"
    );
  });
});
