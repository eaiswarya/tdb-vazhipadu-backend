package com.tdb.vazhipadu.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;

class ApiExceptionHandlerTest {

    @Test
    void dbConstraintViolation_isConflictNotServerError() {
        ProblemDetail pd = new ApiExceptionHandler()
                .constraintViolated(new DataIntegrityViolationException("uq_offering_temple_name"));

        assertThat(pd.getStatus()).isEqualTo(409);
        assertThat(pd.getProperties()).containsEntry("code", "DATA_CONFLICT");
        assertThat(pd.getDetail()).doesNotContain("uq_offering_temple_name");   // no schema details leaked
    }
}
