package com.notgae.backend.studyroom.youtube;

public record ValidatedYoutubeVideo(
        String videoId,
        String title,
        String channelTitle,
        long durationMs
) {
    public ValidatedYoutubeVideo {
        if (videoId == null || videoId.isBlank()) {
            throw new IllegalArgumentException(
                    "YouTube 영상 ID가 필요합니다."
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "영상 제목이 필요합니다."
            );
        }

        if (durationMs <= 0) {
            throw new IllegalArgumentException(
                    "영상 길이는 양수여야 합니다."
            );
        }
    }
}