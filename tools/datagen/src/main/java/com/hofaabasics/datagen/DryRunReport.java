package com.hofaabasics.datagen;

final class DryRunReport {

    static void print(SeedData data, String size) {
        var products = data.products();
        var out = System.out;
        out.printf("%nseed %d, size %s, tenant %s -> fingerprint %s%n", data.seed(), size, data.tenant(), data.fingerprint());
        out.printf("categories %d, products %d, customers %d%n",
                data.categories().size(), products.size(), data.customers().size());
        out.printf("products: %d soft-deleted, %d without image, %d at zero stock, %d below reorder point, %d with accents%n",
                products.stream().filter(SeedData.Product::deleted).count(),
                products.stream().filter(p -> !p.hasImage()).count(),
                products.stream().filter(p -> p.stock() == 0).count(),
                products.stream().filter(p -> p.stock() > 0 && p.stock() < p.reorderPoint()).count(),
                products.stream().filter(p -> !p.name().equals(p.name().replaceAll("[^\\x00-\\x7F]", ""))).count());
        out.println("first products:");
        products.stream().limit(3).forEach(p -> out.printf("  %s  %-45s  $%d.%02d  stock %d%n",
                p.sku(), p.name(), p.listCents() / 100, p.listCents() % 100, p.stock()));
        out.println("first customers:");
        data.customers().stream().limit(3).forEach(c -> out.printf("  %s  %s %s  %s  %s %s%n",
                c.username(), c.firstName(), c.lastName(), c.email(), c.province(), c.postalCode()));
        out.println("dry run: nothing was sent. --mode=api arrives in Phase 3.");
    }

    private DryRunReport() {}
}