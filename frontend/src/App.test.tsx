import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App";
import * as api from "./api";
import type { CharacterSummary } from "./types";

vi.mock("./api");

const mocked = vi.mocked(api);

const zeuh: CharacterSummary = {
  name: "Zeuh",
  realm: "Proudmoore",
  realmSlug: "proudmoore",
  characterClass: "Monk",
  race: "Void Elf",
  faction: "Alliance",
  itemLevel: 636,
  raidProgress: "1/1 H",
  raiderIoScore: 2450,
  achievementPoints: 30255,
  maxedReputations: 3,
  totalMounts: 3,
  totalPets: 2,
  totalToys: 1,
  renderUrl: null,
  renderBounds: null,
};

beforeEach(() => {
  vi.resetAllMocks();
  mocked.fetchRealms.mockResolvedValue([{ slug: "proudmoore", name: "Proudmoore" }]);
  mocked.fetchCharacter.mockResolvedValue(zeuh);
  mocked.fetchRecent.mockResolvedValue([]);
});

describe("App", () => {
  it("renders the auto-loaded default character", async () => {
    render(<App />);

    expect(await screen.findByText("1/1 H")).toBeTruthy();
    expect(screen.getByText("636")).toBeTruthy();
    expect(mocked.fetchCharacter).toHaveBeenCalledWith("proudmoore", "Zeuh");
  });

  it("shows the error banner when a lookup fails", async () => {
    mocked.fetchCharacter.mockRejectedValue(new Error("404 Not Found"));

    render(<App />);

    expect(await screen.findByText("404 Not Found")).toBeTruthy();
  });

  it("shows a realm error with a working retry that the auto-load cannot clobber", async () => {
    mocked.fetchRealms.mockRejectedValueOnce(new Error("realms down"));

    render(<App />);

    const retry = await screen.findByRole("button", { name: "Retry loading realms" });
    // The auto-load finished by now. The realm error must still be up.
    await waitFor(() => expect(mocked.fetchCharacter).toHaveBeenCalled());
    expect(screen.getByText("Failed to load realms.")).toBeTruthy();

    fireEvent.click(retry);

    expect(await screen.findByRole("option", { name: "Proudmoore" })).toBeTruthy();
    expect(screen.queryByText("Failed to load realms.")).toBeNull();
  });

  it("does not clobber input typed while a lookup is in flight", async () => {
    let finish!: (value: CharacterSummary) => void;
    mocked.fetchCharacter.mockImplementation(
      () => new Promise<CharacterSummary>(resolve => { finish = resolve; })
    );

    render(<App />);
    await screen.findByRole("button", { name: /Loading/ });

    // The auto-load for Zeuh is still pending. The user starts a new query.
    const input = screen.getByPlaceholderText("Zeuh") as HTMLInputElement;
    fireEvent.change(input, { target: { value: "Arth" } });

    finish(zeuh);

    await screen.findByRole("button", { name: "Search" });
    expect(input.value).toBe("Arth");
  });

  it("canonicalizes the input to the API casing when it was not edited mid-flight", async () => {
    mocked.fetchCharacter.mockResolvedValue({ ...zeuh, name: "Zeuh" });

    render(<App />);
    await screen.findByText("636");

    const input = screen.getByPlaceholderText("Zeuh") as HTMLInputElement;
    fireEvent.change(input, { target: { value: "zeuh" } });
    fireEvent.click(screen.getByRole("button", { name: "Search" }));

    await waitFor(() => expect(input.value).toBe("Zeuh"));
  });

  it("keeps the search button at a fixed minimum width while loading", async () => {
    let finish!: (value: CharacterSummary) => void;
    mocked.fetchCharacter.mockImplementation(
      () => new Promise<CharacterSummary>(resolve => { finish = resolve; })
    );

    render(<App />);

    const loadingButton = await screen.findByRole("button", { name: /Loading/ });
    expect(loadingButton.className).toContain("min-w-[120px]");

    finish(zeuh);

    const idleButton = await screen.findByRole("button", { name: "Search" });
    expect(idleButton.className).toContain("min-w-[120px]");
  });
});
