package com.algoviz.ai.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@Configuration
public class AiHttpConfig {

    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(4);
    public static final Duration READ_TIMEOUT = Duration.ofSeconds(12);

    @Bean
    public RestClientCustomizer aiRestClientCustomizer() {
        return builder -> {
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(CONNECT_TIMEOUT)
                    .build();
            JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
            requestFactory.setReadTimeout(READ_TIMEOUT);
            builder.requestFactory(requestFactory);
        };
    }
}
