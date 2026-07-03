package com.wowexplorer.blizzard;

import com.wowexplorer.config.BlizzardProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BlizzardTokenServiceTest {

    private static final String TOKEN_URL = "https://oauth.test/token";

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://oauth.test");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final BlizzardTokenService service = new BlizzardTokenService(
            builder.build(),
            new BlizzardProperties("test-id", "test-secret", "us", "en_US",
                    "https://oauth.test", "https://api.test"));

    @Test
    void reusesCachedTokenBeforeExpiry() {
        expectTokenRequest("tok-1");

        assertThat(service.getAccessToken()).isEqualTo("tok-1");
        // A fresh 24h token is nowhere near its refresh window, so no second request.
        assertThat(service.getAccessToken()).isEqualTo("tok-1");
        server.verify();
    }

    @Test
    void invalidateForcesAFreshToken() {
        expectTokenRequest("tok-1");
        expectTokenRequest("tok-2");

        assertThat(service.getAccessToken()).isEqualTo("tok-1");
        service.invalidate();
        assertThat(service.getAccessToken()).isEqualTo("tok-2");
        server.verify();
    }

    @Test
    void emptyTokenResponseThrows() {
        server.expect(requestTo(TOKEN_URL))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(service::getAccessToken).isInstanceOf(IllegalStateException.class);
    }

    private void expectTokenRequest(String token) {
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"access_token\":\"" + token + "\",\"token_type\":\"bearer\",\"expires_in\":86400}",
                        MediaType.APPLICATION_JSON));
    }
}
