package com.hofaabasics.datagen;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.datagen.SeedData.Customer;
import com.hofaabasics.datagen.SeedData.Product;
import com.hofaabasics.datagen.SeedData.Role;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class DemoDataGeneratorTest {

    private final DemoDataGenerator generator = new DemoDataGenerator();
    private final SeedData demo = generator.generate(42, "hofaa", SizePlan.of("demo"));

    @Test
    void theSameSeedGivesExactlyTheSameData() {
        var again = generator.generate(42, "hofaa", SizePlan.of("demo"));
        assertThat(again).isEqualTo(demo);
        assertThat(again.fingerprint()).isEqualTo(demo.fingerprint());
    }

    @Test
    void anotherSeedGivesOtherData() {
        assertThat(generator.generate(7, "hofaa", SizePlan.of("demo")).fingerprint()).isNotEqualTo(demo.fingerprint());
    }

    @Test
    void demoSizeMatchesThePlan() {
        assertThat(demo.categories()).hasSize(30);
        assertThat(demo.products()).hasSize(1_000);
        assertThat(demo.customers()).hasSize(50);
    }

    @Test
    void theAwkwardProductCasesAreAllThere() {
        var products = demo.products();
        assertThat(products).filteredOn(Product::deleted).hasSize(50);                                  // 5 %
        assertThat(products).filteredOn(p -> !p.hasImage()).hasSize(50);                               // 5 %
        assertThat(products).filteredOn(p -> p.stock() == 0).hasSize(10);
        assertThat(products).filteredOn(p -> p.stock() > 0 && p.stock() < p.reorderPoint()).hasSize(20);
        assertThat(products).filteredOn(p -> p.name().chars().anyMatch(c -> c > 127))                  // 3 %, accents
                .hasSize(30)
                .allMatch(p -> p.name().length() >= 40);
    }

    @Test
    void everyCategoryHasProducts() {
        var used = demo.products().stream().map(Product::categoryCode).collect(Collectors.toSet());
        assertThat(used).hasSize(demo.categories().size());
    }

    @Test
    void skusAndEmailsAreUnique() {
        assertThat(demo.products()).extracting(Product::sku).doesNotHaveDuplicates();
        assertThat(demo.customers()).extracting(Customer::email).doesNotHaveDuplicates();
    }

    @Test
    void customersCoverEveryProvinceBothLanguagesAndTheSpecialRoles() {
        assertThat(demo.customers()).extracting(Customer::province).containsAll(DemoDataGenerator.PROVINCES);
        assertThat(demo.customers()).extracting(Customer::language).contains("en", "fr");
        assertThat(demo.customers()).filteredOn(c -> c.role() == Role.HEAVY_BUYER).hasSize(1);
        assertThat(demo.customers()).filteredOn(c -> c.role() == Role.NEVER_ORDERS).hasSize(1);
    }

    @Test
    void postalCodesAreCanadianAndMatchTheProvince() {
        assertThat(demo.customers()).allSatisfy(c -> {
            assertThat(c.postalCode()).matches("[A-Z]\\d[A-Z] \\d[A-Z]\\d");
            assertThat(DemoDataGenerator.POSTAL_FIRST_LETTERS.get(c.province())).contains(c.postalCode().substring(0, 1));
        });
    }
}