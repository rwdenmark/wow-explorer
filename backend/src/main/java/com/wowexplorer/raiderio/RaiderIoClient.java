package com.wowexplorer.raiderio;

import com.wowexplorer.error.NotFoundException;
import com.wowexplorer.error.UpstreamUnavailableException;
import com.wowexplorer.http.ConnectRetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Current-season Mythic+ score and raid progression, fields Blizzard's API doesn't expose cleanly. */
@Component
public class RaiderIoClient {

    private static final Logger log = LoggerFactory.getLogger(RaiderIoClient.class);
    private static final String FIELDS = "mythic_plus_scores_by_season:current,raid_progression";

    private final RestClient restClient;
    private final String region;

    public RaiderIoClient(RestClient raiderIoRestClient,
                          @Value("${raiderio.region:us}") String region) {
        this.restClient = raiderIoRestClient;
        this.region = region;
    }

    // Idempotent GET, so a connect-level failure gets one retry. HTTP error
    // statuses throw the mapped exceptions below and are never retried.
    public Map<String, Object> characterProfile(String realmSlug, String name) {
        return ConnectRetry.get("Raider.IO " + realmSlug + "/" + name,
                () -> doGetProfile(realmSlug, name));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> doGetProfile(String realmSlug, String name) {
        log.debug("Raider.IO GET realm={} name={}", realmSlug, name);
        return restClient.get()
                .uri(uri -> uri.path("/characters/profile")
                        .queryParam("region", region)
                        .queryParam("realm", realmSlug)
                        .queryParam("name", name)
                        .queryParam("fields", FIELDS)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
                    int status = resp.getStatusCode().value();
                    if (status == 400 || status == 404) {
                        // Raider.IO returns 400 for unknown characters with a JSON body.
                        throw new NotFoundException("Raider.IO has no record for " + realmSlug + "/" + name);
                    }
                    if (status == 429) {
                        throw new UpstreamUnavailableException("Raider.IO is rate limiting requests. Try again in a moment.");
                    }
                    throw new IllegalStateException("Raider.IO " + resp.getStatusCode());
                })
                .body(Map.class);
    }
}
