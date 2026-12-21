package com.tdb.vazhipadu.offering;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.tdb.vazhipadu.ApiTestSupport;

class OfferingApiTest extends ApiTestSupport {

    @Test
    void createReturnsOfferingWithLocation() throws Exception {
        long templeId = createTemple("Guruvayur");

        postJson("/api/temples/" + templeId + "/offerings", "{\"name\":\"Pushpanjali\",\"price\":30.00,\"active\":true}")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.templeId").value(templeId))
                .andExpect(jsonPath("$.name").value("Pushpanjali"))
                .andExpect(jsonPath("$.price").value(30.00))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void listReturnsOnlyThatTemplesOfferingsSortedByName() throws Exception {
        long templeId = createTemple("Ambalappuzha");
        long otherTempleId = createTemple("Vaikom");
        createOffering(templeId, "Pushpanjali", "30", true);
        createOffering(templeId, "Archana", "50", false);
        createOffering(otherTempleId, "Ganapathi Homam", "100", true);

        mvc.perform(get("/api/temples/" + templeId + "/offerings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Archana"))
                .andExpect(jsonPath("$[0].active").value(false))
                .andExpect(jsonPath("$[1].name").value("Pushpanjali"));
    }

    @Test
    void updateChangesPriceAndActiveFlag() throws Exception {
        long templeId = createTemple("Chottanikkara");
        long offeringId = createOffering(templeId, "Archana", "50", true);

        mvc.perform(put("/api/offerings/" + offeringId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":55.50,\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(55.50))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void updateUnknownOfferingIs404() throws Exception {
        mvc.perform(put("/api/offerings/999999").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Archana\",\"price\":50,\"active\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void offeringsOfUnknownTempleAre404() throws Exception {
        mvc.perform(get("/api/temples/999999/offerings")).andExpect(status().isNotFound());
        postJson("/api/temples/999999/offerings", "{\"name\":\"Archana\",\"price\":50,\"active\":true}")
                .andExpect(status().isNotFound());
    }

    @Test
    void zeroPriceIsRejected() throws Exception {
        long templeId = createTemple("Ettumanoor");

        postJson("/api/temples/" + templeId + "/offerings", "{\"name\":\"Archana\",\"price\":0,\"active\":true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("price"));
    }

    @Test
    void priceWithMoreThanTwoDecimalsIsRejected() throws Exception {
        long templeId = createTemple("Thiruvalla");

        postJson("/api/temples/" + templeId + "/offerings", "{\"name\":\"Archana\",\"price\":10.005,\"active\":true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("price"));
    }

    @Test
    void missingActiveFlagIsRejected() throws Exception {
        long templeId = createTemple("Haripad");

        postJson("/api/temples/" + templeId + "/offerings", "{\"name\":\"Archana\",\"price\":50}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("active"));
    }
}
