package com.wowexplorer.error;

/**
 * An upstream game API is rate limiting or otherwise refusing us. Maps to a 502
 * so the client sees a retryable upstream problem instead of a generic 500.
 */
public class UpstreamUnavailableException extends RuntimeException {
    public UpstreamUnavailableException(String message) {
        super(message);
    }
}
