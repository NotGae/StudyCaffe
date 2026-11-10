package com.notgae.backend.studysession.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.studystatus.event.RoomStudyStatusChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.StudySessionResponse;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudySessionServiceTest {

    private static final Long ROOM_ID = 10L;
    private static final Long SESSION_ID = 20L;
    private static final UUID MEMBER_ID = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID OTHER_ID = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
    private static final Instant START = Instant.parse("2026-10-15T01:00:00Z");
    private static final List<StudySessionStatus> ACTIVE =
            List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED);

    @Mock StudySessionRepository sessionRepository;
    @Mock StudySessionSegmentRepository segmentRepository;
    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock MemberRepository memberRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    private StudySessionService service;
    private Member member;
    private StudyRoom room;

    @BeforeEach
    void setUp() {
        member = mock(Member.class);
        room = mock(StudyRoom.class);
        service = serviceAt(START);
    }

    private StudySessionService serviceAt(Instant at) {
        return new StudySessionService(
                sessionRepository, segmentRepository, roomRepository, roomMemberRepository,
                memberRepository, Clock.fixed(at, ZoneOffset.UTC), eventPublisher);
    }

    private void stubMembership() {
        when(memberRepository.findByIdForUpdate(MEMBER_ID)).thenReturn(Optional.of(member));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);
        when(room.getId()).thenReturn(ROOM_ID);
        when(member.getId()).thenReturn(MEMBER_ID);
        when(roomMemberRepository.existsByRoomIdAndMemberId(ROOM_ID, MEMBER_ID))
                .thenReturn(true);
    }

    private StudySession newSession() {
        lenient().when(room.getId()).thenReturn(ROOM_ID);
        lenient().when(member.getId()).thenReturn(MEMBER_ID);
        return StudySession.builder().member(member).room(room).now(START).build();
    }

    private void stubOwnedSession(StudySession session) {
        when(memberRepository.findByIdForUpdate(MEMBER_ID))
                .thenReturn(Optional.of(member));

        when(sessionRepository.findById(SESSION_ID))
                .thenReturn(Optional.of(session));
    }

    private void assertError(ErrorCode code, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(code));
    }

    @Test
    @DisplayName("공부 시작: 가입한 회원에게 STUDYING 세션을 생성한다")
    void start_success() {
        stubMembership();

        StudySessionResponse response = service.start(ROOM_ID, MEMBER_ID);

        assertThat(response.status()).isEqualTo(StudySessionStatus.STUDYING);
        assertThat(response.roomId()).isEqualTo(ROOM_ID);
        assertThat(response.memberId()).isEqualTo(MEMBER_ID);
        assertThat(response.startedAt()).isEqualTo(START);
        assertThat(response.currentStudySeconds()).isZero();
        verify(sessionRepository).save(any(StudySession.class));
    }

    @Test
    @DisplayName("공부 시작: 가입하지 않은 방이면 거부한다")
    void start_notJoined() {
        when(memberRepository.findByIdForUpdate(MEMBER_ID)).thenReturn(Optional.of(member));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);

        assertError(ErrorCode.ROOM_NOT_JOINED, () -> service.start(ROOM_ID, MEMBER_ID));
        verify(sessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("공부 시작: 폐쇄된 방이면 거부한다")
    void start_closedRoom() {
        when(memberRepository.findByIdForUpdate(MEMBER_ID)).thenReturn(Optional.of(member));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.CLOSED);

        assertError(ErrorCode.ROOM_NOT_ACTIVE, () -> service.start(ROOM_ID, MEMBER_ID));
        verify(sessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("공부 시작: 기존 활성 세션이 있다면 중복 시작을 차단한다")
    void start_duplicate() {
        when(memberRepository.findByIdForUpdate(MEMBER_ID)).thenReturn(Optional.of(member));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);
        when(roomMemberRepository.existsByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(true);
        when(sessionRepository.existsByMemberIdAndStatusIn(MEMBER_ID, ACTIVE)).thenReturn(true);

        assertError(ErrorCode.SESSION_ALREADY_ACTIVE, () -> service.start(ROOM_ID, MEMBER_ID));
        verify(sessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("일시정지: 30분을 누적한다")
    void pause_success() {
        StudySession session = newSession();
        stubOwnedSession(session);

        StudySessionResponse response = serviceAt(START.plusSeconds(1800))
                .pause(SESSION_ID, MEMBER_ID);

        assertThat(response.status()).isEqualTo(StudySessionStatus.PAUSED);
        assertThat(response.accumulatedSeconds()).isEqualTo(1800L);
        assertThat(response.currentStudySeconds()).isEqualTo(1800L);
        assertThat(response.lastResumedAt()).isNull();
    }

    @Test
    @DisplayName("일시정지: 이미 일시정지한 세션은 재차 중지할 수 없다")
    void pause_invalidState() {
        StudySession session = newSession();
        session.pause(START.plusSeconds(60));
        stubOwnedSession(session);

        assertError(ErrorCode.SESSION_INVALID_STATE,
                () -> serviceAt(START.plusSeconds(70)).pause(SESSION_ID, MEMBER_ID));
    }

    @Test
    @DisplayName("재개: 일시정지 시간을 제외한 뒤 STUDYING 상태로 전환한다")
    void resume_success() {
        StudySession session = newSession();
        session.pause(START.plusSeconds(60));
        stubOwnedSession(session);
        Instant resumeAt = START.plusSeconds(600);

        StudySessionResponse response = serviceAt(resumeAt).resume(SESSION_ID, MEMBER_ID);

        assertThat(response.status()).isEqualTo(StudySessionStatus.STUDYING);
        assertThat(response.accumulatedSeconds()).isEqualTo(60L);
        assertThat(response.lastResumedAt()).isEqualTo(resumeAt);
        assertThat(response.currentStudySeconds()).isEqualTo(60L);
    }

    @Test
    @DisplayName("종료: 공부한 구간만 합산해 COMPLETED로 저장한다")
    void finish_success() {
        StudySession session = newSession();
        session.pause(START.plusSeconds(1800));
        session.resume(START.plusSeconds(2400));
        stubOwnedSession(session);

        StudySessionResponse response = serviceAt(START.plusSeconds(3600))
                .finish(SESSION_ID, MEMBER_ID);

        assertThat(response.status()).isEqualTo(StudySessionStatus.COMPLETED);
        assertThat(response.accumulatedSeconds()).isEqualTo(3000L);
        assertThat(response.currentStudySeconds()).isEqualTo(3000L);
        assertThat(response.endedAt()).isEqualTo(START.plusSeconds(3600));
    }

    @Test
    @DisplayName("일시정지 후 재개 및 종료 시 공부 구간 2개를 저장한다")
    void pauseResumeFinish_savesTwoSegments() {
        // given
        StudySession session = newSession();
        stubOwnedSession(session);

        Instant pauseAt = START.plusSeconds(600);    // 10분 공부
        Instant resumeAt = START.plusSeconds(900);   // 5분 휴식
        Instant finishAt = START.plusSeconds(1200);  // 5분 공부

        // when
        serviceAt(pauseAt).pause(SESSION_ID, MEMBER_ID);
        serviceAt(resumeAt).resume(SESSION_ID, MEMBER_ID);
        serviceAt(finishAt).finish(SESSION_ID, MEMBER_ID);

        // then
        ArgumentCaptor<StudySessionSegment> captor =
                ArgumentCaptor.forClass(StudySessionSegment.class);

        verify(segmentRepository, times(2))
                .save(captor.capture());

        List<StudySessionSegment> segments = captor.getAllValues();

        // 첫 번째 공부 구간: 10분
        StudySessionSegment first = segments.get(0);

        assertThat(first.getSession()).isSameAs(session);
        assertThat(first.getStartedAt()).isEqualTo(START);
        assertThat(first.getEndedAt()).isEqualTo(pauseAt);

        // 두 번째 공부 구간: 5분
        StudySessionSegment second = segments.get(1);

        assertThat(second.getSession()).isSameAs(session);
        assertThat(second.getStartedAt()).isEqualTo(resumeAt);
        assertThat(second.getEndedAt()).isEqualTo(finishAt);

        // 총 누적 공부 시간: 15분 (900초)
        assertThat(session.getAccumulatedSeconds()).isEqualTo(900L);
        assertThat(session.getStatus())
                .isEqualTo(StudySessionStatus.COMPLETED);
    }

    @Test
    @DisplayName("다른 회원의 공부 세션은 조작할 수 없다")
    void pause_notOwner() {

        // given
        StudySession session = newSession();

        Member otherMember = mock(Member.class);

        // 실제 요청자는 OTHER_ID이므로 해당 회원 잠금 설정
        when(memberRepository.findByIdForUpdate(OTHER_ID))
                .thenReturn(Optional.of(otherMember));

        // 다른 회원이 소유한 공부 세션 조회
        when(sessionRepository.findById(SESSION_ID))
                .thenReturn(Optional.of(session));

        // when & then
        assertError(
                ErrorCode.SESSION_ACCESS_DENIED,
                () -> service.pause(SESSION_ID, OTHER_ID)
        );

        // 권한 검증 실패 후 세션 상태는 변경되지 않아야 함
        assertThat(session.getStatus())
                .isEqualTo(StudySessionStatus.STUDYING);
    }

    @Test
    @DisplayName("활성 세션 조회: 경과 시간을 서버 시간 기준으로 반환한다")
    void getActive_success() {
        StudySession session = newSession();
        when(sessionRepository.findByMemberIdAndStatusIn(MEMBER_ID, ACTIVE))
                .thenReturn(Optional.of(session));

        StudySessionResponse response = serviceAt(START.plusSeconds(125))
                .getActive(MEMBER_ID);

        assertThat(response.currentStudySeconds()).isEqualTo(125L);
        assertThat(response.status()).isEqualTo(StudySessionStatus.STUDYING);
    }

    @Test
    @DisplayName("활성 세션이 없으면 SESSION_NOT_FOUND")
    void getActive_notFound() {
        when(sessionRepository.findByMemberIdAndStatusIn(MEMBER_ID, ACTIVE))
                .thenReturn(Optional.empty());

        assertError(ErrorCode.SESSION_NOT_FOUND, () -> service.getActive(MEMBER_ID));
    }

    @Test
    @DisplayName("공부 시작 성공 시 상태 변경 이벤트를 발행한다")
    void start_publishesStudyStatusEvent() {

        // given
        stubMembership();

        // when
        service.start(ROOM_ID, MEMBER_ID);

        // then
        ArgumentCaptor<RoomStudyStatusChangedEvent> captor =
                ArgumentCaptor.forClass(
                        RoomStudyStatusChangedEvent.class
                );

        verify(eventPublisher).publishEvent(
                captor.capture()
        );

        RoomStudyStatusChangedEvent event =
                captor.getValue();

        assertThat(event.roomId()).isEqualTo(ROOM_ID);

        assertThat(event.member().memberId())
                .isEqualTo(MEMBER_ID);

        assertThat(event.member().status().name())
                .isEqualTo("STUDYING");

        assertThat(event.occurredAt())
                .isEqualTo(START);
    }
}
