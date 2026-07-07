package com.wowexplorer.raiderio;

import com.wowexplorer.error.NotFoundException;
import com.wowexplorer.error.UpstreamUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RaiderIoClientTest {

    private static final String PROFILE_URL = "https://raider.test/api/v1/characters/profile";

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://raider.test/api/v1");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final RaiderIoClient client = new RaiderIoClient(builder.build(), "us");

    @Test
    void maps400ToNotFound() {
        // Raider.IO answers 400 for characters it has never crawled.
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> client.characterProfile("proudmoore", "nosuchname"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void maps404ToNotFound() {
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.characterProfile("proudmoore", "nosuchname"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void maps429ToUpstreamUnavailable() {
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> client.characterProfile("proudmoore", "zeuh"))
                .isInstanceOf(UpstreamUnavailableException.class);
    }

    @Test
    void usesTheConfiguredRegion() {
        RestClient.Builder euBuilder = RestClient.builder().baseUrl("https://raider.test/api/v1");
        MockRestServiceServer euServer = MockRestServiceServer.bindTo(euBuilder).build();
        RaiderIoClient euClient = new RaiderIoClient(euBuilder.build(), "eu");
        euServer.expect(requestTo(containsString("region=eu")))
                .andRespond(withSuccess("{\"name\":\"Zeuh\"}", MediaType.APPLICATION_JSON));

        Map<String, Object> profile = euClient.characterProfile("silvermoon", "zeuh");

        assertThat(profile).containsEntry("name", "Zeuh");
        euServer.verify();
    }

    @Test
    void returnsProfileJsonAsMap() {
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withSuccess("{\"name\":\"Zeuh\"}", MediaType.APPLICATION_JSON));

        Map<String, Object> profile = client.characterProfile("proudmoore", "zeuh");

        assertThat(profile).containsEntry("name", "Zeuh");
    }

    @Test
    void retriesOnceOnConnectFailure() {
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withException(new java.net.SocketTimeoutException("read timed out")));
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withSuccess("{\"name\":\"Zeuh\"}", MediaType.APPLICATION_JSON));

        Map<String, Object> profile = client.characterProfile("proudmoore", "zeuh");

        assertThat(profile).containsEntry("name", "Zeuh");
        server.verify();
    }

    // One expectation only. A retry on an HTTP error status would trip the mock
    // server with an unexpected second request.
    @Test
    void doesNotRetryHttpErrorStatuses() {
        server.expect(requestTo(startsWith(PROFILE_URL)))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.characterProfile("proudmoore", "zeuh"))
                .isInstanceOf(NotFoundException.class);
        server.verify();
    }
}
