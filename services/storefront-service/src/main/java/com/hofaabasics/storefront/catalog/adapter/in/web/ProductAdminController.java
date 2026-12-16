package com.hofaabasics.storefront.catalog.adapter.in.web;

import com.hofaabasics.storefront.catalog.domain.port.in.UpdateProduct;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** /api/admin/** is limited to tenant-admin, tenant-support and staff by the platform security chain (Step 3.2). */
@RestController
@RequiredArgsConstructor
class ProductAdminController {
    private final UpdateProduct updateProduct;

    @PutMapping("/api/admin/products/{sku}")
    ResponseEntity<Void> put(@PathVariable @Pattern(regexp = "[A-Z0-9][A-Z0-9-]{2,39}") String sku,
                             @Valid @RequestBody ProductRequest body) {
        updateProduct.update(new UpdateProduct.Command(sku, body.name(), body.category(), body.description(),
                body.attributes(), body.active()));
        return ResponseEntity.noContent().build();
    }

    record ProductRequest(@NotBlank @Size(max = 200) String name,
                          @Size(max = 100) String category,
                          @Size(max = 5000) String description,
                          @Size(max = 50) Map<String, String> attributes,
                          boolean active) {}
}