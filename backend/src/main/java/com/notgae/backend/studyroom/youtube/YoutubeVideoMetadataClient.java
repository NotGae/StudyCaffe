package com.notgae.backend.studyroom.youtube;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Pattern;

public class YoutubeVideoMetadataClient {

    private static final Pattern VIDEO_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{11}$");

    private final RestClient restClient;
    private final String apiKey;

    public YoutubeVideoMetadataClient(
            RestClient restClient,
            String apiKey
    ) {
        this.restClient = restClient;
        this.apiKey = apiKey;
    }

    // ========================================
    // YouTube videos.list 응답 DTO
    // ========================================

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record VideoListResponse(
            List<VideoResource> items
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record VideoResource(
            String id,
            VideoSnippet snippet,
            VideoStatus status,
            VideoContentDetails contentDetails
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record VideoSnippet(
            String title,
            String channelTitle,
            String liveBroadcastContent
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record VideoStatus(
            String privacyStatus,
            Boolean embeddable
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record VideoContentDetails(
            String duration
    ) {}

    // ========================================
    // 메타데이터 검증
    // ========================================

    public ValidatedYoutubeVideo validate(String videoId) {

        if (videoId == null
                || !VIDEO_ID_PATTERN.matcher(videoId).matches()) {
            throw reject("유효하지 않은 YouTube 영상 ID입니다.");
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "YouTube API 키가 설정되지 않았습니다."
            );
        }

        VideoListResponse response;

        try {
            response = restClient.get()
                    .uri(builder -> builder
                            .path("/youtube/v3/videos")
                            .queryParam(
                                    "part",
                                    "snippet,contentDetails,status"
                            )
                            .queryParam("id", videoId)
                            .queryParam("key", apiKey)
                            .build()
                    )
                    .retrieve()
                    .body(VideoListResponse.class);

        } catch (RestClientException ex) {

            // 외부 API 장애, 인증 오류, quota 소진,
            // 네트워크 타임아웃 등
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "YouTube 영상 정보를 조회할 수 없습니다.",
                    ex
            );
        }

        if (response == null || response.items() == null) {
            throw invalidUpstreamResponse();
        }

        if (response.items().isEmpty()) {
            throw reject(
                    "존재하지 않거나 접근할 수 없는 YouTube 영상입니다."
            );
        }

        VideoResource video = response.items().get(0);

        if (video == null
                || !videoId.equals(video.id())
                || video.snippet() == null
                || video.status() == null
                || video.contentDetails() == null) {
            throw invalidUpstreamResponse();
        }

        // 1. 공개 또는 일부 공개 영상만 허용
        String privacy = video.status().privacyStatus();

        if (!"public".equals(privacy)
                && !"unlisted".equals(privacy)) {
            throw reject(
                    "비공개 또는 접근할 수 없는 영상입니다."
            );
        }

        // 2. 외부 사이트 임베드 가능 여부
        if (!Boolean.TRUE.equals(
                video.status().embeddable()
        )) {
            throw reject(
                    "외부 사이트에서 재생할 수 없는 영상입니다."
            );
        }

        // 3. 진행 중이거나 예정된 라이브 제외
        if (!"none".equals(
                video.snippet().liveBroadcastContent()
        )) {
            throw reject(
                    "라이브 방송 및 예정된 방송은 신청할 수 없습니다."
            );
        }

        // 4. ISO 8601 영상 길이 변환
        long durationMs;

        try {
            String rawDuration =
                    video.contentDetails().duration();

            if (rawDuration == null) {
                throw invalidUpstreamResponse();
            }

            durationMs = Duration
                    .parse(rawDuration)
                    .toMillis();

        } catch (DateTimeParseException | ArithmeticException ex) {
            throw invalidUpstreamResponse();
        }

        if (durationMs <= 0) {
            throw reject(
                    "영상 길이를 확인할 수 없습니다."
            );
        }

        // 5. 제목과 채널명 정리
        String title = normalize(
                video.snippet().title(),
                255
        );

        String channelTitle = normalize(
                video.snippet().channelTitle(),
                255
        );

        if (title == null) {
            throw invalidUpstreamResponse();
        }

        return new ValidatedYoutubeVideo(
                videoId,
                title,
                channelTitle,
                durationMs
        );
    }

    // ========================================
    // 내부 유틸리티
    // ========================================

    private String normalize(String value, int maxLength) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.strip();

        int codePoints = normalized.codePointCount(
                0,
                normalized.length()
        );

        if (codePoints <= maxLength) {
            return normalized;
        }

        int endIndex = normalized.offsetByCodePoints(
                0,
                maxLength
        );

        return normalized.substring(0, endIndex);
    }

    private ResponseStatusException reject(String message) {
        return new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                message
        );
    }

    private ResponseStatusException invalidUpstreamResponse() {
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "YouTube API 응답이 올바르지 않습니다."
        );
    }
}