package com.tdb.vazhipadu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Base for API tests: a running context with MockMvc, plus helpers that create data through the API itself. */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected long createTemple(String name) throws Exception {
        return idOf(postJson("/api/temples", "{\"name\":\"%s\"}".formatted(name)).andExpect(status().isCreated()));
    }

    protected long createOffering(long templeId, String name, String price, boolean active) throws Exception {
        return createOffering(templeId, name, price, active, null);
    }

    protected long createOffering(long templeId, String name, String price, boolean active, Integer dailyLimit)
            throws Exception {
        String body = "{\"name\":\"%s\",\"price\":%s,\"active\":%s,\"dailyLimit\":%s}"
                .formatted(name, price, active, dailyLimit);
        return idOf(postJson("/api/temples/" + templeId + "/offerings", body).andExpect(status().isCreated()));
    }

    /** Places an order for one offering line and expects it to succeed. */
    protected long placeOrder(long templeId, long offeringId, int quantity, String bookingDate, String phone)
            throws Exception {
        String body = """
                {"templeId":%d,"bookingDate":"%s","devoteeName":"Devotee","devoteePhone":"%s","nakshatra":"ASHWINI",
                 "items":[{"offeringId":%d,"quantity":%d}]}""".formatted(templeId, bookingDate, phone, offeringId, quantity);
        return idOf(postJson("/api/orders", body).andExpect(status().isCreated()));
    }

    protected long idOf(ResultActions result) throws Exception {
        JsonNode node = json.readTree(result.andReturn().getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
