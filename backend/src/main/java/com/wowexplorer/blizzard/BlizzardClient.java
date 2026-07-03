package com.wowexplorer.blizzard;

import com.wowexplorer.config.BlizzardProperties;
import com.wowexplorer.error.NotFoundException;
import com.wowexplorer.error.UpstreamUnavailableException;
import com.wowexplorer.http.ConnectRetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Thin wrapper around the Blizzard WoW API. Every call attaches a fresh OAuth token
 * and the right namespace + locale. Returns raw JSON maps so the calling service
 * can pull only the fields it needs.
 */
@Component
public class BlizzardClient {

    private static final Logger log = LoggerFactory.getLogger(BlizzardClient.class);

    private final RestClient apiClient;
    private final BlizzardTokenService tokenService;
    private final BlizzardProperties props;

    public BlizzardClient(RestClient blizzardApiClient,
                          BlizzardTokenService tokenService,
                          BlizzardProperties props) {
        this.apiClient = blizzardApiClient;
        this.tokenService = tokenService;
        this.props = props;
    }

    public Map<String, Object> realmIndex() {
        return get("/data/wow/realm/index", props.dynamicNamespace());
    }

    public Map<String, Object> characterProfile(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name, props.profileNamespace());
    }

    public Map<String, Object> characterMedia(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name + "/character-media",
                props.profileNamespace());
    }

    public Map<String, Object> characterAchievements(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name + "/achievements",
                props.profileNamespace());
    }

    public Map<String, Object> characterMounts(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name + "/collections/mounts",
                props.profileNamespace());
    }

    public Map<String, Object> characterPets(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name + "/collections/pets",
                props.profileNamespace());
    }

    public Map<String, Object> characterToys(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name + "/collections/toys",
                props.profileNamespace());
    }

    public Map<String, Object> characterReputations(String realmSlug, String name) {
        return get("/profile/wow/character/" + realmSlug + "/" + name + "/reputations",
                props.profileNamespace());
    }

    /** Static game-data for a reputation faction, including {@code is_renown} and {@code renown_tiers}. */
    public Map<String, Object> reputationFaction(int factionId) {
        return get("/data/wow/reputation-faction/" + factionId, props.staticNamespace());
    }

    // Every call here is an idempotent GET, so ConnectRetry gives each attempt one
    // retry when the connection itself fails. HTTP error statuses are never retried.
    private Map<String, Object> get(String path, String namespace) {
        try {
            return ConnectRetry.get(path, () -> doGet(path, namespace));
        } catch (UnauthorizedException first) {
            // Blizzard sometimes rejects a token before its advertised expiry.
            // Drop the cached one and retry the request once with a fresh token.
            log.warn("Blizzard 401 on {}, refreshing token and retrying once", path);
            tokenService.invalidate();
            return ConnectRetry.get(path, () -> doGet(path, namespace));
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> doGet(String path, String namespace) {
        log.debug("GET {} namespace={}", path, namespace);
        return apiClient.get()
                .uri(uri -> uri.path(path)
                        .queryParam("namespace", namespace)
                        .queryParam("locale", props.locale())
                        .build())
                .headers(authHeader())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
                    int status = resp.getStatusCode().value();
                    if (status == 404) {
                        throw new NotFoundException("Blizzard 404: " + path);
                    }
                    if (status == 401) {
                        throw new UnauthorizedException("Blizzard 401: " + path);
                    }
                    if (status == 429) {
                        throw new UpstreamUnavailableException("Blizzard is rate limiting requests. Try again in a moment.");
                    }
                    throw new IllegalStateException("Blizzard 4xx (" + resp.getStatusCode() + "): " + path);
                })
                .body(Map.class);
    }

    private Consumer<HttpHeaders> authHeader() {
        return h -> h.setBearerAuth(tokenService.getAccessToken());
    }

    /**
     * Internal signal that the current token was rejected. Extends IllegalStateException
     * so a second 401 on the retry surfaces like any other unexpected 4xx.
     */
    private static final class UnauthorizedException extends IllegalStateException {
        UnauthorizedException(String message) {
            super(message);
        }
    }
}
