package com.wowexplorer.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BlizzardPropertiesTest {

    private final BlizzardProperties props = new BlizzardProperties(
            "my-client-id", "super-secret-value", "us", "en_US",
            "https://oauth.test", "https://api.test");

    // Records generate a toString containing every component, which would put the
    // client secret into any log line that prints the properties. The override masks it.
    @Test
    void toStringMasksTheClientSecret() {
        String text = props.toString();

        assertThat(text).doesNotContain("super-secret-value");
        assertThat(text).contains("clientSecret=****");
    }

    @Test
    void toStringKeepsTheNonSecretFields() {
        String text = props.toString();

        assertThat(text)
                .contains("my-client-id")
                .contains("us")
                .contains("en_US")
                .contains("https://oauth.test")
                .contains("https://api.test");
    }

    @Test
    void namespacesDeriveFromRegion() {
        assertThat(props.dynamicNamespace()).isEqualTo("dynamic-us");
        assertThat(props.profileNamespace()).isEqualTo("profile-us");
        assertThat(props.staticNamespace()).isEqualTo("static-us");
    }
}
