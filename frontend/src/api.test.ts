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

  it("surfaces the message field from the backend's JSON error body", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: "Not Found",
      json: () => Promise.resolve({
        status: 404,
        error: "Not Found",
        message: "Blizzard 404: /profile/wow/character/proudmoore/zeuh",
        timestamp: "2026-07-07T00:00:00Z",
      }),
    }));

    await expect(fetchCharacter("proudmoore", "Zeuh")).rejects.toThrow(
      "Blizzard 404: /profile/wow/character/proudmoore/zeuh"
    );
  });

  it("falls back to a generic message when the error body is not JSON", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
      ok: false,
      status: 502,
      statusText: "Bad Gateway",
      json: () => Promise.reject(new SyntaxError("not json")),
    }));

    await expect(fetchCharacter("proudmoore", "Zeuh")).rejects.toThrow(
      "Request failed (502 Bad Gateway)"
    );
  });

  it("falls back to a generic message when the JSON body has no message field", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: "Internal Server Error",
      json: () => Promise.resolve({ oops: true }),
    }));

    await expect(fetchCharacter("proudmoore", "Zeuh")).rejects.toThrow(
      "Request failed (500 Internal Server Error)"
    );
  });
});
