
package com.notgae.backend.studysession;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
        }
)
@Import(StudySessionStatisticsIntegrationTest.TestConfig.class)
class StudySessionStatisticsIntegrationTest {

    private static final Instant NOW =
            Instant.parse("2026-10-16T01:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("statistics_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired MockMvc mockMvc;
    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomRepository roomRepository;
    @Autowired StudySessionRepository sessionRepository;
    @Autowired StudySessionSegmentRepository segmentRepository;

    private UUID memberId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        Member member = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "statistics-" + suffix + "@test.local",
                        "통계 테스트 회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "statistics-" + suffix
                )
        );

        memberId = member.getId();

        StudyRoom room = roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(member)
                        .name("통계 통합 테스트룸")
                        .description("Statistics test")
                        .capacity(2)
                        .build()
        );

        // 완료된 공부
        // KST: 10월 15일 23:30 ~ 10월 16일 00:30
        Instant firstStart =
                Instant.parse("2026-10-15T14:30:00Z");

        Instant firstEnd =
                Instant.parse("2026-10-15T15:30:00Z");

        StudySession completed = StudySession.builder()
                .member(member)
                .room(room)
                .now(firstStart)
                .build();

        completed.finish(firstEnd);
        sessionRepository.saveAndFlush(completed);

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(
                        completed,
                        firstStart,
                        firstEnd
                )
        );

        // 진행 중인 공부
        // KST: 10월 16일 09:55 시작
        Instant runningStart =
                Instant.parse("2026-10-16T00:55:00Z");

        StudySession running = StudySession.builder()
                .member(member)
                .room(room)
                .now(runningStart)
                .build();

        sessionRepository.saveAndFlush(running);
    }

    private UsernamePasswordAuthenticationToken signedIn() {
        CustomOAuth2User principal =
                mock(CustomOAuth2User.class);

        when(principal.getMemberId()).thenReturn(memberId);

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void statistics_fullIntegration() throws Exception {

        // 오늘: 00:00~00:30 + 09:55~10:00 = 2,100초
        mockMvc.perform(
                        get("/api/study-sessions/statistics/today")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-10-16"))
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(2100))
                .andExpect(jsonPath("$.dailyStudyTimes[0].studySeconds")
                        .value(2100));

        // 이번 주: 15일 1,800초 + 16일 2,100초
        mockMvc.perform(
                        get("/api/study-sessions/statistics/week")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-10-12"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-10-18"))
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(3900))
                .andExpect(jsonPath("$.dailyStudyTimes.length()")
                        .value(7))
                .andExpect(jsonPath("$.dailyStudyTimes[3].studySeconds")
                        .value(1800))
                .andExpect(jsonPath("$.dailyStudyTimes[4].studySeconds")
                        .value(2100));

        // 이번 달: 31일 반환, 총 3,900초
        mockMvc.perform(
                        get("/api/study-sessions/statistics/month")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-10-01"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-10-31"))
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(3900))
                .andExpect(jsonPath("$.dailyStudyTimes.length()")
                        .value(31))
                .andExpect(jsonPath("$.dailyStudyTimes[14].studySeconds")
                        .value(1800))
                .andExpect(jsonPath("$.dailyStudyTimes[15].studySeconds")
                        .value(2100));
    }

    @Test
    void statistics_unauthenticated() throws Exception {
        for (String path : List.of("today", "week", "month")) {
            mockMvc.perform(
                    get("/api/study-sessions/statistics/{path}", path)
            ).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void statistics_isolatedByMember() throws Exception {
        // given - 회원 B 생성
        String suffix = UUID.randomUUID().toString();

        Member otherMember = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "other-" + suffix + "@test.local",
                        "다른 회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "other-" + suffix
                )
        );

        StudyRoom otherRoom = roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(otherMember)
                        .name("다른 회원 스터디룸")
                        .description("회원별 통계 격리 테스트")
                        .capacity(2)
                        .build()
        );

        // 회원 B: 10월 16일 07:00 ~ 07:20 (KST)
        Instant start =
                Instant.parse("2026-10-15T22:00:00Z");

        Instant end =
                Instant.parse("2026-10-15T22:20:00Z");

        StudySession otherSession = StudySession.builder()
                .member(otherMember)
                .room(otherRoom)
                .now(start)
                .build();

        otherSession.finish(end);
        sessionRepository.saveAndFlush(otherSession);

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(
                        otherSession,
                        start,
                        end
                )
        );

        // when & then - 회원 A의 통계
        mockMvc.perform(
                        get("/api/study-sessions/statistics/today")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(2100));

        // when & then - 회원 B의 통계
        mockMvc.perform(
                        get("/api/study-sessions/statistics/today")
                                .with(authentication(
                                        signedInAs(otherMember.getId())
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(1200))
                .andExpect(jsonPath(
                        "$.dailyStudyTimes[0].studySeconds"
                ).value(1200));
    }

    private UsernamePasswordAuthenticationToken signedInAs(
            UUID targetMemberId
    ) {
        CustomOAuth2User principal =
                mock(CustomOAuth2User.class);

        when(principal.getMemberId())
                .thenReturn(targetMemberId);

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }
}
