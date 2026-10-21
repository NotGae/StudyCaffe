package com.notgae.backend.global.exception;

import jakarta.persistence.OptimisticLockException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(
            BusinessException exception
    ) {
        ErrorCode errorCode = exception.getErrorCode();

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                errorCode.getStatus(),
                errorCode.getMessage()
        );

        problem.setTitle(errorCode.name());

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(problem);
    }
    @ExceptionHandler({
            ObjectOptimisticLockingFailureException.class,
            OptimisticLockException.class
    })
    public ResponseEntity<ProblemDetail> handleOptimisticLockException(
            Exception exception
    ) {
        ErrorCode errorCode = ErrorCode.SESSION_CONCURRENT_MODIFICATION;

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                errorCode.getStatus(),
                errorCode.getMessage()
        );

        problem.setTitle(errorCode.name());

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(problem);
    }
}