package com.notgae.backend.studyroom.youtube;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
public class YoutubeDataApiConfig {

    @Bean("youtubeDataRestClient")
    public RestClient youtubeDataRestClient(
            RestClient.Builder builder
    ) {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));

        return builder
                .baseUrl("https://www.googleapis.com")
                .requestFactory(factory)
                .build();
    }

    @Bean
    public YoutubeVideoMetadataClient youtubeVideoMetadataClient(
            @Qualifier("youtubeDataRestClient")
            RestClient restClient,

            @Value("${youtube.data-api-key:}")
            String apiKey
    ) {
        return new YoutubeVideoMetadataClient(
                restClient,
                apiKey
        );
    }
}