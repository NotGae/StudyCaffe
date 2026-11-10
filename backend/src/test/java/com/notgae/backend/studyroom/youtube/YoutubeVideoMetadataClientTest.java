package com.notgae.backend.studyroom.youtube;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class YoutubeVideoMetadataClientTest {

    private static final String VIDEO_ID = "abcdefghijk";

    private MockRestServiceServer server;
    private YoutubeVideoMetadataClient client;

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://www.googleapis.com");

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        client = new YoutubeVideoMetadataClient(
                builder.build(),
                "test-api-key"
        );
    }

    private void respondWith(String json) {

        server.expect(requestTo(
                        containsString("/youtube/v3/videos")
                ))
                .andExpect(method(HttpMethod.GET))
                .andExpect(request -> {
                    var query = UriComponentsBuilder
                            .fromUri(request.getURI())
                            .build()
                            .getQueryParams();

                    assertThat(query.getFirst("id"))
                            .isEqualTo(VIDEO_ID);

                    assertThat(query.getFirst("key"))
                            .isEqualTo("test-api-key");
                })
                .andRespond(
                        withSuccess(
                                json,
                                MediaType.APPLICATION_JSON
                        )
                );
    }

    private String videoResponse(
            String privacy,
            boolean embeddable,
            String live,
            String duration
    ) {
        return """
                {
                  "items": [
                    {
                      "id": "%s",
                      "snippet": {
                        "title": "테스트 영상",
                        "channelTitle": "테스트 채널",
                        "liveBroadcastContent": "%s"
                      },
                      "status": {
                        "privacyStatus": "%s",
                        "embeddable": %s
                      },
                      "contentDetails": {
                        "duration": "%s"
                      }
                    }
                  ]
                }
                """.formatted(
                VIDEO_ID,
                live,
                privacy,
                embeddable,
                duration
        );
    }

    @Test
    void publicVideo_isAccepted() {

        respondWith(videoResponse(
                "public", true, "none", "PT12M34S"
        ));

        ValidatedYoutubeVideo result =
                client.validate(VIDEO_ID);

        assertThat(result.videoId()).isEqualTo(VIDEO_ID);
        assertThat(result.title()).isEqualTo("테스트 영상");
        assertThat(result.channelTitle()).isEqualTo("테스트 채널");
        assertThat(result.durationMs()).isEqualTo(754_000L);

        server.verify();
    }

    @Test
    void unlistedVideo_isAccepted() {

        respondWith(videoResponse(
                "unlisted", true, "none", "PT5M"
        ));

        assertThat(client.validate(VIDEO_ID).durationMs())
                .isEqualTo(300_000L);

        server.verify();
    }

    @Test
    void nonexistentVideo_isRejected() {

        respondWith("""
                {"items":[]}
                """);

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY);

        server.verify();
    }

    @Test
    void privateVideo_isRejected() {

        respondWith(videoResponse(
                "private", true, "none", "PT5M"
        ));

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY);

        server.verify();
    }

    @Test
    void notEmbeddableVideo_isRejected() {

        respondWith(videoResponse(
                "public", false, "none", "PT5M"
        ));

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY);

        server.verify();
    }

    @Test
    void liveVideo_isRejected() {

        respondWith(videoResponse(
                "public", true, "live", "PT5M"
        ));

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY);

        server.verify();
    }

    @Test
    void upcomingLiveVideo_isRejected() {

        respondWith(videoResponse(
                "public", true, "upcoming", "PT5M"
        ));

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY);

        server.verify();
    }

    @Test
    void zeroDuration_isRejected() {

        respondWith(videoResponse(
                "public", true, "none", "PT0S"
        ));

        assertRejected(HttpStatus.UNPROCESSABLE_ENTITY);

        server.verify();
    }

    @Test
    void malformedDuration_isRejected() {

        respondWith(videoResponse(
                "public", true, "none", "NOT_DURATION"
        ));

        assertRejected(HttpStatus.BAD_GATEWAY);

        server.verify();
    }

    @Test
    void youtubeApiFailure_returns503() {

        server.expect(requestTo(
                        containsString("/youtube/v3/videos")
                ))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertRejected(HttpStatus.SERVICE_UNAVAILABLE);

        server.verify();
    }

    @Test
    void missingApiKey_returns503() {

        client = new YoutubeVideoMetadataClient(
                RestClient.create(),
                ""
        );

        assertRejected(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void invalidVideoId_isRejectedBeforeApiCall() {

        assertThatThrownBy(() ->
                client.validate("invalid!")
        )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException error =
                            (ResponseStatusException) ex;

                    assertThat(error.getStatusCode())
                            .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                });
    }

    private void assertRejected(HttpStatus expectedStatus) {

        assertThatThrownBy(() ->
                client.validate(VIDEO_ID)
        )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException error =
                            (ResponseStatusException) ex;

                    assertThat(error.getStatusCode())
                            .isEqualTo(expectedStatus);
                });
    }
}