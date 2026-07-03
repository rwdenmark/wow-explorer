package com.wowexplorer.character;

import com.wowexplorer.blizzard.BlizzardClient;
import com.wowexplorer.error.NotFoundException;
import com.wowexplorer.raiderio.RaiderIoClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CharacterServiceTest {

    @Mock BlizzardClient blizzard;
    @Mock RaiderIoClient raiderIo;
    @Mock CharacterLookupRepository lookupRepo;
    @Mock RenderBoundsService renderBounds;
    @Mock RenownService renown;
    @InjectMocks CharacterService service;

    @Test
    void buildsSummaryFromAllSources() {
        givenBlizzardProfile();
        givenBlizzardMedia();
        givenBlizzardAchievements();
        givenBlizzardMounts();
        givenBlizzardPets();
        givenBlizzardToys();
        givenBlizzardReputations();
        givenRaiderIo();

        CharacterSummary summary = service.getSummary("proudmoore", "Zeuh");

        assertThat(summary.name()).isEqualTo("Zeuh");
        assertThat(summary.realm()).isEqualTo("Proudmoore");
        assertThat(summary.faction()).isEqualTo("Horde");
        assertThat(summary.itemLevel()).isEqualTo(636);
        assertThat(summary.achievementPoints()).isEqualTo(28310);
        assertThat(summary.maxedReputations()).isEqualTo(3);
        assertThat(summary.totalMounts()).isEqualTo(3);
        assertThat(summary.totalPets()).isEqualTo(2);
        assertThat(summary.totalToys()).isEqualTo(1);
        assertThat(summary.raidProgress()).isEqualTo("8/8 H");
        assertThat(summary.raiderIoScore()).isEqualTo(2450.0);
        assertThat(summary.renderUrl()).isEqualTo("https://render/main-raw.png");
    }

    @Test
    void currentTierWinsOverOlderRaidWithMoreKills() {
        givenBlizzardProfile();
        givenBlizzardMedia();
        givenBlizzardAchievements();
        givenBlizzardMounts();
        // Raider.IO orders raid_progression newest first. The newest entry here is an
        // announced raid with zero kills, then the current tier, then an old farm raid
        // with far more kills. The summary must come from the current tier.
        Map<String, Object> progression = new LinkedHashMap<>();
        progression.put("the-venomous-abyss", Map.of(
                "summary", "",
                "normal_bosses_killed", 0,
                "heroic_bosses_killed", 0,
                "mythic_bosses_killed", 0
        ));
        progression.put("sporefall", Map.of(
                "summary", "1/1 H",
                "normal_bosses_killed", 0,
                "heroic_bosses_killed", 1,
                "mythic_bosses_killed", 0
        ));
        progression.put("liberation-of-undermine", Map.of(
                "summary", "8/8 M",
                "normal_bosses_killed", 8,
                "heroic_bosses_killed", 8,
                "mythic_bosses_killed", 8
        ));
        given(raiderIo.characterProfile("proudmoore", "zeuh"))
                .willReturn(Map.of("raid_progression", progression));

        CharacterSummary summary = service.getSummary("proudmoore", "Zeuh");

        assertThat(summary.raidProgress()).isEqualTo("1/1 H");
    }

    @Test
    void raidProgressIsNullWhenNoRaidHasKills() {
        givenBlizzardProfile();
        givenBlizzardMedia();
        givenBlizzardAchievements();
        givenBlizzardMounts();
        given(raiderIo.characterProfile("proudmoore", "zeuh")).willReturn(Map.of(
                "raid_progression", Map.of("the-venomous-abyss", Map.of(
                        "summary", "",
                        "normal_bosses_killed", 0,
                        "heroic_bosses_killed", 0,
                        "mythic_bosses_killed", 0
                ))
        ));

        CharacterSummary summary = service.getSummary("proudmoore", "Zeuh");

        assertThat(summary.raidProgress()).isNull();
    }

    @Test
    void tolerates_missing_raiderio_profile() {
        givenBlizzardProfile();
        givenBlizzardMedia();
        givenBlizzardAchievements();
        givenBlizzardMounts();
        given(raiderIo.characterProfile(anyString(), anyString()))
                .willThrow(new NotFoundException("no raider.io"));

        CharacterSummary summary = service.getSummary("proudmoore", "Zeuh");

        assertThat(summary.raiderIoScore()).isNull();
        assertThat(summary.raidProgress()).isNull();
        assertThat(summary.itemLevel()).isEqualTo(636);
    }

    @Test
    void tolerates_raiderio_outage() {
        givenBlizzardProfile();
        givenBlizzardMedia();
        givenBlizzardAchievements();
        givenBlizzardMounts();
        given(raiderIo.characterProfile(anyString(), anyString()))
                .willThrow(new IllegalStateException("Raider.IO 429"));

        CharacterSummary summary = service.getSummary("proudmoore", "Zeuh");

        assertThat(summary.raiderIoScore()).isNull();
        assertThat(summary.raidProgress()).isNull();
        assertThat(summary.itemLevel()).isEqualTo(636);
    }

    private void givenBlizzardProfile() {
        given(blizzard.characterProfile("proudmoore", "zeuh")).willReturn(Map.of(
                "name", "Zeuh",
                "equipped_item_level", 636,
                "realm", Map.of("name", "Proudmoore", "slug", "proudmoore"),
                "character_class", Map.of("name", "Mage"),
                "race", Map.of("name", "Troll"),
                "faction", Map.of("type", "HORDE", "name", "Horde")
        ));
    }

    private void givenBlizzardMedia() {
        given(blizzard.characterMedia("proudmoore", "zeuh")).willReturn(Map.of(
                "assets", List.of(
                        Map.of("key", "avatar", "value", "https://render/avatar.png"),
                        Map.of("key", "main-raw", "value", "https://render/main-raw.png")
                )
        ));
    }

    private void givenBlizzardAchievements() {
        given(blizzard.characterAchievements("proudmoore", "zeuh"))
                .willReturn(Map.of("total_points", 28310, "total_quantity", 1900));
    }

    private void givenBlizzardMounts() {
        given(blizzard.characterMounts("proudmoore", "zeuh")).willReturn(Map.of(
                "mounts", List.of(Map.of("id", 1), Map.of("id", 2), Map.of("id", 3))
        ));
    }

    private void givenBlizzardPets() {
        given(blizzard.characterPets("proudmoore", "zeuh")).willReturn(Map.of(
                "pets", List.of(Map.of("id", 1), Map.of("id", 2))
        ));
    }

    private void givenBlizzardToys() {
        given(blizzard.characterToys("proudmoore", "zeuh")).willReturn(Map.of(
                "toys", List.of(Map.of("id", 1))
        ));
    }

    private void givenBlizzardReputations() {
        given(blizzard.characterReputations("proudmoore", "zeuh")).willReturn(Map.of(
                "reputations", List.of(
                        // maxed: terminal classic standing (max == 0)
                        Map.of("faction", Map.of("id", 100, "name", "Argent Dawn"),
                                "standing", Map.of("raw", 42000, "value", 0, "max", 0, "tier", 7, "name", "Exalted")),
                        // not maxed: still progressing within the tier
                        Map.of("faction", Map.of("id", 101, "name", "Booty Bay"),
                                "standing", Map.of("raw", 9650, "value", 650, "max", 12000, "tier", 5, "name", "Honored")),
                        // maxed friendship rank (max == 0)
                        Map.of("faction", Map.of("id", 102, "name", "Brann"),
                                "standing", Map.of("raw", 20000, "value", 0, "max", 0, "tier", 8, "name", "Mastermind")),
                        // renown at its cap -> maxed
                        Map.of("faction", Map.of("id", 2510, "name", "Valdrakken Accord"),
                                "standing", Map.of("raw", 75000, "value", 0, "max", 2500, "renown_level", 30, "name", "Renown 30")),
                        // renown below its cap -> not maxed
                        Map.of("faction", Map.of("id", 2564, "name", "Loamm Niffen"),
                                "standing", Map.of("raw", 25000, "value", 0, "max", 2500, "renown_level", 10, "name", "Renown 10"))
                )
        ));
        given(renown.maxRenownLevel(2510)).willReturn(30); // Valdrakken Accord cap -> level 30 is maxed
        given(renown.maxRenownLevel(2564)).willReturn(20); // Loamm Niffen cap -> level 10 not maxed
    }

    private void givenRaiderIo() {
        given(raiderIo.characterProfile("proudmoore", "zeuh")).willReturn(Map.of(
                "raid_progression", Map.of(
                        "liberation-of-undermine", Map.of(
                                "summary", "8/8 H",
                                "normal_bosses_killed", 8,
                                "heroic_bosses_killed", 8,
                                "mythic_bosses_killed", 0
                        )
                ),
                "mythic_plus_scores_by_season", List.of(
                        Map.of("scores", Map.of("all", 2450.0))
                )
        ));
    }
}
