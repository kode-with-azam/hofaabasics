package com.hofaabasics.datagen;

import com.hofaabasics.datagen.SeedData.Category;
import com.hofaabasics.datagen.SeedData.Customer;
import com.hofaabasics.datagen.SeedData.Product;
import com.hofaabasics.datagen.SeedData.Role;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import net.datafaker.Faker;

/**
 * Builds the demo data in memory. Never call UUID.randomUUID(), Instant.now() or Math.random() here:
 * anything not taken from the seeded Random makes two runs differ.
 */
public final class DemoDataGenerator {

    static final List<String> PROVINCES =
            List.of("AB", "BC", "MB", "NB", "NL", "NS", "NT", "NU", "ON", "PE", "QC", "SK", "YT");

    /** Canada Post: the first letter of a postal code tells the province. */
    static final Map<String, String> POSTAL_FIRST_LETTERS = Map.ofEntries(
            Map.entry("NL", "A"), Map.entry("NS", "B"), Map.entry("PE", "C"), Map.entry("NB", "E"),
            Map.entry("QC", "GHJ"), Map.entry("ON", "KLMNP"), Map.entry("MB", "R"), Map.entry("SK", "S"),
            Map.entry("AB", "T"), Map.entry("BC", "V"), Map.entry("NT", "X"), Map.entry("NU", "X"),
            Map.entry("YT", "Y"));

    private static final String POSTAL_LETTERS = "ABCEGHJKLMNPRSTVWXYZ";   // D, F, I, O, Q and U are never used

    private static final List<String> ACCENTED_PRODUCTS =
            List.of("Théière émaillée", "Cafetière à piston", "Écharpe tricotée", "Sérigraphie encadrée", "Crème hydratante");

    public SeedData generate(long seed, String tenant, SizePlan plan) {
        if (plan.customers() < PROVINCES.size() + 2) {
            throw new IllegalArgumentException("need at least " + (PROVINCES.size() + 2) + " customers");
        }
        var random = new Random(seed);
        var en = new Faker(Locale.CANADA, random);             // both fakers share ONE Random,
        var fr = new Faker(Locale.CANADA_FRENCH, random);      // so the call order alone decides every value

        var categories = categories(plan.categories(), en);
        var products = products(plan.products(), categories, en, fr, random);
        var customers = customers(plan.customers(), en, fr, random);
        return new SeedData(seed, tenant, categories, products, customers);
    }

    private List<Category> categories(int count, Faker en) {
        var names = new HashSet<String>();
        var result = new ArrayList<Category>();
        for (int i = 0; i < count; i++) {
            String name = en.commerce().department();
            if (!names.add(name)) name = name + " " + (i + 1);   // department names repeat; keep them unique
            result.add(new Category("CAT-%03d".formatted(i + 1), name));
        }
        return result;
    }

    private List<Product> products(int count, List<Category> categories, Faker en, Faker fr, Random random) {
        // Pick the awkward cases up front from a shuffled list of positions: exact counts, no overlaps
        var picker = new Picker(count, random);
        Set<Integer> deleted      = picker.take(count * 5 / 100);
        Set<Integer> accented     = picker.take(count * 3 / 100);
        Set<Integer> noImage      = picker.take(count * 5 / 100);
        Set<Integer> zeroStock    = picker.take(Math.min(10, count / 20));
        Set<Integer> belowReorder = picker.take(Math.min(20, count / 10));

        var result = new ArrayList<Product>();
        for (int i = 0; i < count; i++) {
            String name = accented.contains(i)
                    ? ACCENTED_PRODUCTS.get(random.nextInt(ACCENTED_PRODUCTS.size()))
                      + " en " + en.commerce().material().toLowerCase(Locale.ROOT)
                      + ", édition " + fr.address().cityName() + " (" + fr.color().name() + ")"
                    : en.commerce().productName();
            int reorderPoint = 10;
            int stock = zeroStock.contains(i) ? 0
                      : belowReorder.contains(i) ? 1 + random.nextInt(reorderPoint - 1)
                      : 20 + random.nextInt(181);
            var attributes = new TreeMap<>(Map.of("colour", en.color().name(), "material", en.commerce().material()));
            result.add(new Product(
                    "SKU-%05d".formatted(i + 1),
                    name,
                    categories.get(i % categories.size()).code(),      // round robin: every category gets products
                    en.lorem().sentence(12),
                    Collections.unmodifiableSortedMap(attributes),
                    (4 + random.nextInt(496)) * 100L + 99,             // $4.99 to $499.99
                    stock, reorderPoint,
                    !noImage.contains(i),
                    deleted.contains(i)));
        }
        return result;
    }

    private List<Customer> customers(int count, Faker en, Faker fr, Random random) {
        var result = new ArrayList<Customer>();
        for (int i = 0; i < count; i++) {
            // the first 13 customers cover every province and territory; the rest are spread at random
            String province = i < PROVINCES.size() ? PROVINCES.get(i) : PROVINCES.get(random.nextInt(PROVINCES.size()));
            boolean french = province.equals("QC") || (i >= PROVINCES.size() && random.nextInt(4) == 0);
            Faker faker = french ? fr : en;
            String first = faker.name().firstName();
            String last = faker.name().lastName();
            Role role = i == 0 ? Role.HEAVY_BUYER : i == 1 ? Role.NEVER_ORDERS : Role.REGULAR;
            result.add(new Customer(
                    "customer-%04d".formatted(i + 1),
                    first, last,
                    ascii(first + "." + last) + "." + (i + 1) + "@example.com",   // example.com never receives mail
                    french ? "fr" : "en",
                    province,
                    faker.address().city(),
                    postalCode(province, random),
                    role));
        }
        return result;
    }

    private static String postalCode(String province, Random random) {
        String firsts = POSTAL_FIRST_LETTERS.get(province);
        return "" + firsts.charAt(random.nextInt(firsts.length()))
                + random.nextInt(10)
                + POSTAL_LETTERS.charAt(random.nextInt(POSTAL_LETTERS.length()))
                + " " + random.nextInt(10)
                + POSTAL_LETTERS.charAt(random.nextInt(POSTAL_LETTERS.length()))
                + random.nextInt(10);
    }

    /** "Hélène.Côté" -> "helene.cote": e-mail local parts stay plain ASCII. */
    private static String ascii(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z.]", "");
    }

    /** Hands out positions 0..n-1 in a seeded random order, each at most once. */
    private static final class Picker {
        private final List<Integer> order;
        private int next = 0;

        Picker(int n, Random random) {
            order = new ArrayList<>(IntStream.range(0, n).boxed().toList());
            Collections.shuffle(order, random);
        }

        Set<Integer> take(int count) {
            var taken = Set.copyOf(order.subList(next, next + count));
            next += count;
            return taken;
        }
    }
}