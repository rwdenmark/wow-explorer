package com.wowexplorer.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RestClientConfigTest {

    // A socket that accepts the TCP handshake (backlog) but never sends a response.
    // The read timeout on the shared request factory must cut the call off instead
    // of letting the request thread hang forever.
    @Test
    void readTimeoutAbortsARequestThatNeverGetsAResponse() throws Exception {
        try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            RestClient client = RestClient.builder()
                    .baseUrl("http://127.0.0.1:" + silent.getLocalPort())
                    .requestFactory(RestClientConfig.requestFactory(
                            Duration.ofSeconds(2), Duration.ofMillis(250)))
                    .build();

            assertThatThrownBy(() -> client.get().uri("/anything").retrieve().body(String.class))
                    .isInstanceOf(ResourceAccessException.class);
        }
    }
}
