package com.hofaabasics.datagen;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
class DataGenRunner implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) {
        long seed     = Long.parseLong(option(args, "seed", "42"));
        String size   = option(args, "size", "demo");
        String tenant = option(args, "tenant", "hofaa");
        String mode   = option(args, "mode", "dry-run");

        var data = new DemoDataGenerator().generate(seed, tenant, SizePlan.of(size));

        switch (mode) {
            case "dry-run" -> DryRunReport.print(data, size);
            case "api" -> throw new IllegalStateException(
                    "--mode=api sends the data through the admin APIs, which arrive in Phase 3. Use --mode=dry-run for now.");
            default -> throw new IllegalArgumentException("--mode must be dry-run or api, not: " + mode);
        }
    }

    // --seed=42 on the command line -> "42"; missing -> the default
    private static String option(ApplicationArguments args, String name, String fallback) {
        var values = args.getOptionValues(name);
        return values == null || values.isEmpty() ? fallback : values.getFirst();
    }
}