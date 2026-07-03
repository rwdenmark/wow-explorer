package com.wowexplorer.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFoundKeepsItsMessage() {
        ResponseEntity<Map<String, Object>> resp =
                handler.handleNotFound(new NotFoundException("no such character"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resp.getBody()).containsEntry("message", "no such character");
    }

    @Test
    void badInputMapsTo400WithItsMessage() {
        ResponseEntity<Map<String, Object>> resp =
                handler.handleBadRequest(new IllegalArgumentException("limit must be between 1 and 100"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).containsEntry("message", "limit must be between 1 and 100");
    }

    @Test
    void upstreamRateLimitMapsTo502() {
        ResponseEntity<Map<String, Object>> resp =
                handler.handleUpstreamUnavailable(new UpstreamUnavailableException("Blizzard is rate limiting requests. Try again in a moment."));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(resp.getBody()).containsEntry("message", "Blizzard is rate limiting requests. Try again in a moment.");
    }

    @Test
    void catchAllHidesInternalDetailsFromClients() {
        ResponseEntity<Map<String, Object>> resp =
                handler.handleAny(new RuntimeException("jdbc url and other internals"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(resp.getBody()).containsEntry("message", "Something went wrong talking to the game APIs. Try again.");
    }
}
