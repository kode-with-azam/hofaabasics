package com.hofaabasics.storefront.catalog;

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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.context.annotation.Import;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)     // Postgres, Mongo, Redis, Kafka test containers: never the local databases
class ProductApiIT {

    @Autowired MockMvc mvc;

    private static RequestPostProcessor admin()    { return jwt().authorities(new SimpleGrantedAuthority("ROLE_tenant-admin")); }
    private static RequestPostProcessor customer() { return jwt().authorities(new SimpleGrantedAuthority("ROLE_customer")); }

    private static String body(String name, boolean active) {
        return """
            {"name":"%s","category":"laptops","description":"A light laptop","attributes":{"ram":"16 GB"},"active":%s}
            """.formatted(name, active);
    }

    @Test
    void anAdminSavesAProductAndAnyoneCanReadIt() throws Exception {
        mvc.perform(put("/api/admin/products/IT-LAP-001").with(admin()).contentType(APPLICATION_JSON).content(body("Laptop 14", true)))
           .andExpect(status().isNoContent());

        mvc.perform(get("/api/products/IT-LAP-001"))                          // no token: public
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.name").value("Laptop 14"))
           .andExpect(jsonPath("$.attributes.ram").value("16 GB"));
    }

    @Test
    void anUnknownSkuIs404WithItsCode() throws Exception {
        mvc.perform(get("/api/products/NO-SUCH-SKU"))
           .andExpect(status().isNotFound())
           .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void anInactiveProductIsHiddenFromShoppers() throws Exception {
        mvc.perform(put("/api/admin/products/IT-OLD-001").with(admin()).contentType(APPLICATION_JSON).content(body("Old model", false)))
           .andExpect(status().isNoContent());

        mvc.perform(get("/api/products/IT-OLD-001")).andExpect(status().isNotFound());
    }

    @Test
    void aCustomerCannotChangeProducts() throws Exception {
        mvc.perform(put("/api/admin/products/IT-LAP-002").with(customer()).contentType(APPLICATION_JSON).content(body("Hacked", true)))
           .andExpect(status().isForbidden());
    }

    @Test
    void aBlankNameOrBadSkuIsRejected() throws Exception {
        mvc.perform(put("/api/admin/products/IT-LAP-003").with(admin()).contentType(APPLICATION_JSON).content(body("", true)))
           .andExpect(status().isBadRequest())
           .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(put("/api/admin/products/bad sku").with(admin()).contentType(APPLICATION_JSON).content(body("X", true)))
           .andExpect(status().isBadRequest());
    }
}