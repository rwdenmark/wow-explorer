package com.wowexplorer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestClientConfig {

    // Same mechanism as RenderBoundsService, a JDK HttpClient with an explicit connect
    // timeout, plus a read timeout on the request factory. Without these a hung upstream
    // holds the request thread until the platform kills it.
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    // The OAuth token endpoint is a small fixed payload, so it gets a tight read timeout.
    // Profile and Raider.IO responses can be large (collections), so they get more room.
    private static final Duration OAUTH_READ_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration API_READ_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public RestClient blizzardOauthRestClient(BlizzardProperties props) {
        return RestClient.builder()
                .baseUrl(props.oauthBaseUrl())
                .requestFactory(requestFactory(CONNECT_TIMEOUT, OAUTH_READ_TIMEOUT))
                .build();
    }

    @Bean
    public RestClient blizzardApiRestClient(BlizzardProperties props) {
        return RestClient.builder()
                .baseUrl(props.apiBaseUrl())
                .requestFactory(requestFactory(CONNECT_TIMEOUT, API_READ_TIMEOUT))
                .build();
    }

    @Bean
    public RestClient raiderIoRestClient(@Value("${raiderio.base-url}") String baseUrl) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory(CONNECT_TIMEOUT, API_READ_TIMEOUT))
                .build();
    }

    // Package-private so the timeout behavior is testable with short durations.
    static ClientHttpRequestFactory requestFactory(Duration connectTimeout, Duration readTimeout) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .connectTimeout(connectTimeout)
                        .build());
        factory.setReadTimeout(readTimeout);
        return factory;
    }
}
