package com.notgae.backend.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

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
}