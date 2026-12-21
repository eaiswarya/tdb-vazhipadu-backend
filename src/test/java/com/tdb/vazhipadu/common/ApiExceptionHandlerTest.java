package com.tdb.vazhipadu.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void unexpectedErrorReturns500WithoutLeakingTheMessage() {
        ProblemDetail pd = handler.unexpected(new IllegalStateException("db password is hunter2"));

        assertThat(pd.getStatus()).isEqualTo(500);
        assertThat(pd.getDetail()).isEqualTo("Unexpected error");
        assertThat(pd.toString()).doesNotContain("hunter2");
    }

    @Test
    void lockTimeoutIsARetryable503NotA500() {
        ResponseEntity<ProblemDetail> response =
                handler.lockTimeout(new CannotAcquireLockException("Timeout trying to lock table"));

        assertThat(response.getStatusCode().value()).isEqualTo(503);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("1");
        assertThat(response.getBody().getProperties()).containsEntry("code", "BOOKING_BUSY");
    }

    @Test
    void businessRuleCarriesMachineReadableCode() {
        ProblemDetail pd = handler.conflict(new BusinessRuleException("OFFERING_INACTIVE", "Offering 3 is inactive"));

        assertThat(pd.getStatus()).isEqualTo(409);
        assertThat(pd.getProperties()).containsEntry("code", "OFFERING_INACTIVE");
    }
}
