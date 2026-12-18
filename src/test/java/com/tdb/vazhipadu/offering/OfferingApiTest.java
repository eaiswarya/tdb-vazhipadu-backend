package com.tdb.vazhipadu.offering;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OfferingApiTest {

    @Autowired
    MockMvc mvc;

    long templeId;

    @BeforeEach
    void createTemple() throws Exception {
        String body = mvc.perform(post("/api/temples").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sree Padmanabha\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        templeId = ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void createOffering_defaultsToActive_andIsListed() throws Exception {
        mvc.perform(post("/api/temples/{t}/offerings", templeId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pushpanjali\",\"price\":30.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.price").value(30.00));

        mvc.perform(get("/api/temples/{t}/offerings", templeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Pushpanjali"));
    }

    @Test
    void deactivateOffering_viaUpdate() throws Exception {
        String body = mvc.perform(post("/api/temples/{t}/offerings", templeId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":50}"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();

        mvc.perform(put("/api/temples/{t}/offerings/{id}", templeId, id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":50,\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void invalidPrice_isRejectedWithProblemJson() throws Exception {
        mvc.perform(post("/api/temples/{t}/offerings", templeId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("price"));
    }

    @Test
    void duplicateOfferingName_isConflict() throws Exception {
        String req = "{\"name\":\"Archana\",\"price\":50}";
        mvc.perform(post("/api/temples/{t}/offerings", templeId).contentType(MediaType.APPLICATION_JSON).content(req))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/temples/{t}/offerings", templeId).contentType(MediaType.APPLICATION_JSON).content(req))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OFFERING_NAME_TAKEN"));
    }

    @Test
    void unknownTemple_isNotFound() throws Exception {
        mvc.perform(get("/api/temples/{t}/offerings", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
