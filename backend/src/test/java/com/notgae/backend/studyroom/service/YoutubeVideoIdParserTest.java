package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.service.YoutubeVideoIdParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.*;

class YoutubeVideoIdParserTest {

    private static final String VIDEO_ID = "dQw4w9WgXcQ";

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ?t=42",
            "https://youtube.com/shorts/dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ",
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=60"
    })
    void validUrls_extractVideoId(String url) {
        assertThat(YoutubeVideoIdParser.extract(url))
                .isEqualTo(VIDEO_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://evil-youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtube.com.evil.com/watch?v=dQw4w9WgXcQ",
            "http://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=invalid",
            "https://www.youtube.com/watch",
            "https://www.youtube.com/playlist?list=PL123",
            "https://youtu.be/invalid",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&v=jNQXAC9IVRw",
            "not-a-url"
    })
    void invalidUrls_areRejected(String url) {

        assertThatThrownBy(
                () -> YoutubeVideoIdParser.extract(url)
        ).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void nullUrl_isRejected() {
        assertThatThrownBy(
                () -> YoutubeVideoIdParser.extract(null)
        ).isInstanceOf(ResponseStatusException.class);
    }
}