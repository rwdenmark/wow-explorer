package com.wowexplorer.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.ResourceAccessException;

import java.util.function.Supplier;

/**
 * One retry for idempotent GETs that fail before an HTTP status comes back.
 * Spring surfaces connect refusals, timeouts, and dropped connections as
 * ResourceAccessException. HTTP error responses throw other exception types
 * and never land here, so a 4xx or 5xx is never retried.
 */
public final class ConnectRetry {

    private static final Logger log = LoggerFactory.getLogger(ConnectRetry.class);

    private ConnectRetry() {
    }

    public static <T> T get(String what, Supplier<T> call) {
        try {
            return call.get();
        } catch (ResourceAccessException first) {
            log.warn("Connect failure on {} ({}), retrying once", what, first.getMessage());
            return call.get();
        }
    }
}
