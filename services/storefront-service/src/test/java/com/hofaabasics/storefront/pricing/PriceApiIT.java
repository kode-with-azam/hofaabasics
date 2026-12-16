package com.hofaabasics.storefront.pricing;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hofaabasics.storefront.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PriceApiIT {

    @Autowired MockMvc mvc;

    private static RequestPostProcessor admin()    { return jwt().authorities(new SimpleGrantedAuthority("ROLE_tenant-admin")); }
    private static RequestPostProcessor customer() { return jwt().authorities(new SimpleGrantedAuthority("ROLE_customer")); }

    private void setPrice(String sku, long cents) throws Exception {
        mvc.perform(put("/api/admin/prices/" + sku).with(admin()).contentType(APPLICATION_JSON)
                .content("{\"listCents\":" + cents + "}"))
           .andExpect(status().isNoContent());
    }

    @Test
    void knownSkusArePricedInCentsAndUnknownOnesAreLeftOut() throws Exception {
        setPrice("PR-LAP-001", 129900);
        setPrice("PR-MOU-001", 2999);

        mvc.perform(get("/api/prices").param("sku", "PR-LAP-001", "PR-MOU-001", "PR-NONE-001"))   // no token: public
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.currency").value("CAD"))
           .andExpect(jsonPath("$.prices.PR-LAP-001").value(129900))
           .andExpect(jsonPath("$.prices.PR-MOU-001").value(2999))
           .andExpect(jsonPath("$.prices.PR-NONE-001").doesNotExist());
    }

    @Test
    void changingAListPriceShowsAtOnce() throws Exception {
        setPrice("PR-KEY-001", 8999);
        setPrice("PR-KEY-001", 7999);

        mvc.perform(get("/api/prices").param("sku", "PR-KEY-001"))
           .andExpect(jsonPath("$.prices.PR-KEY-001").value(7999));
    }

    @Test
    void aCustomerCannotSetPrices() throws Exception {
        mvc.perform(put("/api/admin/prices/PR-HACK-001").with(customer()).contentType(APPLICATION_JSON).content("{\"listCents\":1}"))
           .andExpect(status().isForbidden());
    }

    @Test
    void badInputIsRejected() throws Exception {
        mvc.perform(put("/api/admin/prices/PR-ZERO-001").with(admin()).contentType(APPLICATION_JSON).content("{\"listCents\":0}"))
           .andExpect(status().isBadRequest());
        mvc.perform(get("/api/prices").param("sku", "bad sku"))
           .andExpect(status().isBadRequest());
    }
}