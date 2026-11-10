
package com.notgae.backend.studyroom.filter;

import com.notgae.backend.studyroom.service.StudyRoomRecoveryGate;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "notgae.playlist.recovery",
        name = "enabled",
        havingValue = "true"
)
public class StudyRoomRecoveryGateFilter
        extends OncePerRequestFilter {

    private final StudyRoomRecoveryGate recoveryGate;

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();

        String prefix =
                request.getContextPath() + "/api/study-rooms";

        return !path.equals(prefix)
                && !path.startsWith(prefix + "/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (!recoveryGate.isReady()) {

            response.setStatus(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE
            );

            response.setHeader("Retry-After", "2");

            response.setContentType(
                    "application/json;charset=UTF-8"
            );

            response.getWriter().write(
                    "{\"message\":\"스터디룸 재생 상태 복구 중입니다.\"}"
            );

            return;
        }

        filterChain.doFilter(request, response);
    }
}
