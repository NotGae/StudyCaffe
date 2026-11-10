package com.notgae.backend.studyroom.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class YoutubeVideoIdParser {

    private static final Pattern VIDEO_ID =
            Pattern.compile("^[A-Za-z0-9_-]{11}$");

    private static final Set<String> YOUTUBE_HOSTS = Set.of(
            "youtube.com",
            "www.youtube.com",
            "m.youtube.com",
            "music.youtube.com"
    );

    private YoutubeVideoIdParser() {}

    public static String extract(String input) {

        if (input == null
                || input.isBlank()
                || input.length() > 2048) {
            throw invalidUrl();
        }

        try {
            URI uri = URI.create(input.trim());

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null
                    || uri.getPort() != -1) {
                throw invalidUrl();
            }

            String host = uri.getHost()
                    .toLowerCase(Locale.ROOT);

            String path = uri.getPath();

            String videoId;

            if ("youtu.be".equals(host)) {

                videoId = singlePathSegment(path);

            } else if (YOUTUBE_HOSTS.contains(host)) {

                if ("/watch".equals(path)) {
                    videoId = findVideoQueryParam(
                            uri.getRawQuery()
                    );

                } else {
                    String[] segments = path.split("/");

                    if (segments.length != 3
                            || !Set.of(
                            "shorts",
                            "live",
                            "embed"
                    ).contains(segments[1])) {
                        throw invalidUrl();
                    }

                    videoId = segments[2];
                }

            } else if ("www.youtube-nocookie.com".equals(host)) {

                String[] segments = path.split("/");

                if (segments.length != 3
                        || !"embed".equals(segments[1])) {
                    throw invalidUrl();
                }

                videoId = segments[2];

            } else {
                throw invalidUrl();
            }

            if (videoId == null
                    || !VIDEO_ID.matcher(videoId).matches()) {
                throw invalidUrl();
            }

            return videoId;

        } catch (IllegalArgumentException ex) {
            throw invalidUrl();
        }
    }

    private static String singlePathSegment(String path) {
        if (path == null || !path.matches("^/[A-Za-z0-9_-]{11}$")) {
            throw invalidUrl();
        }

        return path.substring(1);
    }

    private static String findVideoQueryParam(String query) {

        if (query == null) {
            throw invalidUrl();
        }

        var matches = Arrays.stream(query.split("&"))
                .filter(part -> part.startsWith("v="))
                .map(part -> URLDecoder.decode(
                        part.substring(2),
                        StandardCharsets.UTF_8
                ))
                .toList();

        if (matches.size() != 1) {
            throw invalidUrl();
        }

        return matches.get(0);
    }

    private static ResponseStatusException invalidUrl() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "올바른 YouTube 영상 URL이 아닙니다."
        );
    }
}