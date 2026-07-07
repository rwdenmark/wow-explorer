package com.wowexplorer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "blizzard")
public record BlizzardProperties(
        String clientId,
        String clientSecret,
        String region,
        String locale,
        String oauthBaseUrl,
        String apiBaseUrl
) {
    public String dynamicNamespace() {
        return "dynamic-" + region;
    }

    public String profileNamespace() {
        return "profile-" + region;
    }

    public String staticNamespace() {
        return "static-" + region;
    }

    /** Masks the client secret so accidental logging of this record never leaks it. */
    @Override
    public String toString() {
        return "BlizzardProperties[clientId=" + clientId
                + ", clientSecret=****"
                + ", region=" + region
                + ", locale=" + locale
                + ", oauthBaseUrl=" + oauthBaseUrl
                + ", apiBaseUrl=" + apiBaseUrl
                + "]";
    }
}
