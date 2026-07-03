package com.wowexplorer.blizzard;

import com.wowexplorer.config.BlizzardProperties;
import com.wowexplorer.error.NotFoundException;
import com.wowexplorer.error.UpstreamUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BlizzardClientTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://api.test");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final BlizzardTokenService tokenService = mock(BlizzardTokenService.class);
    private final BlizzardClient client = new BlizzardClient(
            builder.build(),
            tokenService,
            new BlizzardProperties("test-id", "test-secret", "us", "en_US",
                    "https://oauth.test", "https://api.test"));

    @Test
    void retriesOnceWithFreshTokenAfter401() {
        given(tokenService.getAccessToken()).willReturn("stale-token", "fresh-token");
        server.expect(requestTo(startsWith("https://api.test/data/wow/realm/index")))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        server.expect(requestTo(startsWith("https://api.test/data/wow/realm/index")))
                .andRespond(withSuccess("{\"realms\":[]}", MediaType.APPLICATION_JSON));

        Map<String, Object> result = client.realmIndex();

        assertThat(result).containsKey("realms");
        verify(tokenService).invalidate();
        server.verify();
    }

    @Test
    void retriesOnceOnConnectFailure() {
        given(tokenService.getAccessToken()).willReturn("tok");
        server.expect(requestTo(startsWith("https://api.test/data/wow/realm/index")))
                .andRespond(withException(new SocketTimeoutException("read timed out")));
        server.expect(requestTo(startsWith("https://api.test/data/wow/realm/index")))
                .andRespond(withSuccess("{\"realms\":[]}", MediaType.APPLICATION_JSON));

        Map<String, Object> result = client.realmIndex();

        assertThat(result).containsKey("realms");
        server.verify();
    }

    @Test
    void givesUpAfterSecondConnectFailure() {
        given(tokenService.getAccessToken()).willReturn("tok");
        server.expect(requestTo(startsWith("https://api.test/data/wow/realm/index")))
                .andRespond(withException(new SocketTimeoutException("read timed out")));
        server.expect(requestTo(startsWith("https://api.test/data/wow/realm/index")))
                .andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(client::realmIndex)
                .isInstanceOf(ResourceAccessException.class);
        server.verify();
    }

    @Test
    void maps404ToNotFound() {
        given(tokenService.getAccessToken()).willReturn("tok");
        server.expect(requestTo(startsWith("https://api.test/profile/wow/character/")))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.characterProfile("proudmoore", "zeuh"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void maps429ToUpstreamUnavailable() {
        given(tokenService.getAccessToken()).willReturn("tok");
        server.expect(requestTo(startsWith("https://api.test/profile/wow/character/")))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> client.characterProfile("proudmoore", "zeuh"))
                .isInstanceOf(UpstreamUnavailableException.class);
    }
}
