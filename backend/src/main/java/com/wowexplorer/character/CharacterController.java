package com.wowexplorer.character;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/characters")
public class CharacterController {

    private static final int MAX_INPUT_LENGTH = 100;
    private static final int MAX_RECENT_LIMIT = 100;

    private final CharacterService characterService;
    private final LookupRecorder lookupRecorder;

    public CharacterController(CharacterService characterService, LookupRecorder lookupRecorder) {
        this.characterService = characterService;
        this.lookupRecorder = lookupRecorder;
    }

    @GetMapping("/recent")
    public List<RecentCharacter> recent(@RequestParam(defaultValue = "10") int limit) {
        if (limit < 1 || limit > MAX_RECENT_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_RECENT_LIMIT);
        }
        return characterService.recentLookups(limit);
    }

    @DeleteMapping("/recent/{realmSlug}/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forget(@PathVariable String realmSlug, @PathVariable String name) {
        characterService.forgetLookup(normalize(realmSlug, "realm"), normalize(name, "name"));
    }

    @GetMapping("/{realmSlug}/{name}")
    public CharacterSummary getCharacter(@PathVariable String realmSlug,
                                         @PathVariable String name) {
        String slug = normalize(realmSlug, "realm");
        String charName = normalize(name, "name");
        CharacterSummary summary = characterService.getSummary(slug, charName);
        // Recording lives here instead of inside getSummary. @Cacheable skips the
        // service method body on a hit, so recording there missed cached searches.
        // Here every successful lookup bumps the recent list, cached or not.
        lookupRecorder.record(slug, charName);
        return summary;
    }

    /**
     * Rejects junk input with a 400 before we spend any Blizzard quota on it, and
     * lowercases so the character cache and its eviction always key on the same string.
     */
    private static String normalize(String value, String field) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        if (trimmed.length() > MAX_INPUT_LENGTH) {
            throw new IllegalArgumentException(field + " must be at most " + MAX_INPUT_LENGTH + " characters");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }
}
