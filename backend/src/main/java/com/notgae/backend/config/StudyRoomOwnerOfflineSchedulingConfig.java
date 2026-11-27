package com.notgae.backend.config;

import com.notgae.backend.realtime.presence.service.StudyRoomOwnerLookupRetryCoordinator;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerOfflineGraceCoordinator;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class StudyRoomOwnerOfflineSchedulingConfig {

    @Bean("ownerOfflineGraceTaskScheduler")
    @ConditionalOnProperty(
            prefix = "notgae.playlist.owner-offline",
            name = "enabled",
            havingValue = "true"
    )
    public ThreadPoolTaskScheduler ownerOfflineGraceTaskScheduler() {

        ThreadPoolTaskScheduler scheduler =
                new ThreadPoolTaskScheduler();

        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("owner-offline-");
        scheduler.setRemoveOnCancelPolicy(true);
        scheduler.setWaitForTasksToCompleteOnShutdown(false);

        return scheduler;
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(
            prefix = "notgae.playlist.owner-offline",
            name = "enabled",
            havingValue = "true"
    )
    public AutoCloseable ownerOfflineReconcileRunner(
            StudyRoomOwnerOfflineGraceCoordinator graceCoordinator,
            StudyRoomOwnerLookupRetryCoordinator lookupRetryCoordinator,
            @Value("${notgae.playlist.owner-offline.retry-seconds:2}")
            long retrySeconds
    ) {
        long intervalSeconds = Math.max(1L, retrySeconds);
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "owner-offline-reconcile-");
            thread.setDaemon(true);
            return thread;
        });

        executor.scheduleWithFixedDelay(
                () -> runReconcileSweep(graceCoordinator, lookupRetryCoordinator),
                intervalSeconds,
                intervalSeconds,
                TimeUnit.SECONDS
        );

        return executor::shutdownNow;
    }

    public static void runReconcileSweep(
            StudyRoomOwnerOfflineGraceCoordinator graceCoordinator,
            StudyRoomOwnerLookupRetryCoordinator lookupRetryCoordinator
    ) {
        try {
            graceCoordinator.reconcileUnscheduled();
        } catch (RuntimeException ex) {
            log.error("Owner offline grace reconcile sweep failed", ex);
        }
        try {
            lookupRetryCoordinator.reconcileUnscheduled();
        } catch (RuntimeException ex) {
            log.error("Owner lookup retry reconcile sweep failed", ex);
        }
    }
}