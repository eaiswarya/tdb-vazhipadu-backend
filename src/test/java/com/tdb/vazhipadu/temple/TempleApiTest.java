package com.tdb.vazhipadu.temple;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.tdb.vazhipadu.ApiTestSupport;

class TempleApiTest extends ApiTestSupport {

    @Test
    void createdTempleCanBeFetchedById() throws Exception {
        long id = idOf(postJson("/api/temples", "{\"name\":\"  Sabarimala  \"}")
                .andExpect(status().isCreated()));

        mvc.perform(get("/api/temples/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sabarimala"));
    }

    @Test
    void blankNameIsRejected() throws Exception {
        postJson("/api/temples", "{\"name\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void unknownTempleIs404ProblemJson() throws Exception {
        mvc.perform(get("/api/temples/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Temple 999999 not found"));
    }

    @Test
    void nonNumericIdIs400ProblemJson() throws Exception {
        mvc.perform(get("/api/temples/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
