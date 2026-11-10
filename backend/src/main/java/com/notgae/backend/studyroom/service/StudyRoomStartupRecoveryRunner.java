package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.repository
        .StudyRoomStartupRecoveryScanRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(
        prefix = "notgae.playlist.recovery",
        name = "enabled",
        havingValue = "true"
)
public class StudyRoomStartupRecoveryRunner
        implements ApplicationRunner {

    private final StudyRoomStartupRecoveryScanRepository scanRepository;
    private final StudyRoomStartupRecoveryTxService recoveryTxService;
    private final StudyRoomRecoveryGate recoveryGate;

    private final int batchSize;

    public StudyRoomStartupRecoveryRunner(
            StudyRoomStartupRecoveryScanRepository scanRepository,
            StudyRoomStartupRecoveryTxService recoveryTxService,
            StudyRoomRecoveryGate recoveryGate,

            @Value("${notgae.playlist.recovery.batch-size:100}")
            int batchSize
    ) {
        if (batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException(
                    "recovery.batch-size는 1~1000이어야 합니다."
            );
        }

        this.scanRepository = scanRepository;
        this.recoveryTxService = recoveryTxService;
        this.recoveryGate = recoveryGate;
        this.batchSize = batchSize;
    }

    @Override
    public void run(ApplicationArguments args) {

        log.info("Study room startup recovery started");

        long lastRoomId = 0L;
        long scannedCount = 0L;
        long recoveredCount = 0L;

        /*
         * 복구 과정은 의도적으로 @Transactional이 아니다.
         *
         * 각 방의 recoverOne()에서
         * 독립적인 트랜잭션이 시작되고 커밋된다.
         */
        while (true) {

            List<Long> roomIds = scanRepository.scanAfter(
                    lastRoomId,
                    batchSize
            );

            if (roomIds.isEmpty()) {
                break;
            }

            for (Long roomId : roomIds) {

                try {

                    boolean recovered =
                            recoveryTxService.recoverOne(roomId);

                    scannedCount++;

                    if (recovered) {
                        recoveredCount++;
                    }

                    lastRoomId = roomId;

                } catch (RuntimeException ex) {

                    /*
                     * 복구 실패 상태로 서버를 정상 구동하지 않는다.
                     *
                     * ApplicationRunner 실패로
                     * Spring Boot 시작이 실패한다.
                     *
                     * 이미 복구된 방은 멱등 처리되므로
                     * 이후 재시작 시 안전하게 재검사할 수 있다.
                     */
                    log.error(
                            "Study room recovery failed: roomId={}",
                            roomId,
                            ex
                    );

                    throw new IllegalStateException(
                            "스터디룸 재생 상태 복구에 실패했습니다. roomId="
                                    + roomId,
                            ex
                    );
                }
            }

            if (roomIds.size() < batchSize) {
                break;
            }
        }

        recoveryGate.markCompleted();

        log.info(
                "Study room startup recovery completed: scanned={}, recovered={}",
                scannedCount,
                recoveredCount
        );
    }
}