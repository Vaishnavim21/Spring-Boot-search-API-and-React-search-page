package com.searchhub.catalog.seed;

import java.util.ArrayList;
import java.util.List;

import com.searchhub.catalog.product.Category;
import com.searchhub.catalog.product.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/**
 * Seeds 7 fixed fixtures plus 50,000 generated products (50,007 total) when the collection is empty.
 * Generated data is deterministic, and none of the generated names start with "alpha", "ab" or "a+b",
 * so the fixtures stay the only matches for those prefixes.
 */
@Component
@ConditionalOnProperty(prefix = "searchhub.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final int GENERATED_ROWS = 50_000;
    private static final int BATCH_SIZE = 1_000;

    private static final String[][] NOUNS = {
            /* TOOLS       */ {"Bolt Set", "Drill Bit", "Hammer", "Wrench", "Level", "Clamp"},
            /* OFFICE      */ {"Stapler", "Notebook", "Pen Set", "Desk Lamp", "Folder", "Marker"},
            /* ELECTRONICS */ {"Cable", "Charger", "Keyboard", "Monitor", "Router", "Webcam"},
    };

    private final MongoTemplate mongoTemplate;

    public DataSeeder(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (mongoTemplate.count(new Query(), Product.class) > 0) {
            log.info("Products collection already has data; skipping seed.");
            return;
        }
        mongoTemplate.insert(fixtures(), Product.class);

        for (int start = 1; start <= GENERATED_ROWS; start += BATCH_SIZE) {
            List<Product> batch = new ArrayList<>(BATCH_SIZE);
            for (int i = start; i < start + BATCH_SIZE && i <= GENERATED_ROWS; i++) {
                batch.add(generated(i));
            }
            mongoTemplate.insert(batch, Product.class);
        }
        log.info("Seeded {} products.", GENERATED_ROWS + fixtures().size());
    }

    public static List<Product> fixtures() {
        return List.of(
                Product.of("FIX-001", "Alpha Drill", Category.TOOLS, 10000, true),
                Product.of("FIX-002", "Alpha Drill", Category.TOOLS, 12000, true),
                Product.of("FIX-003", "Alpha Driver", Category.TOOLS, 8500, true),
                Product.of("FIX-004", "Alpha Hidden", Category.TOOLS, 9900, false),
                Product.of("FIX-005", "A+B Adapter", Category.ELECTRONICS, 2500, true),
                Product.of("FIX-006", "AB Adapter", Category.ELECTRONICS, 2400, true),
                Product.of("FIX-007", "Alpha Notebook", Category.OFFICE, 4500, true));
    }

    static Product generated(int i) {
        int categoryIndex = i % 3;
        Category category = Category.values()[categoryIndex];
        String[] nouns = NOUNS[categoryIndex];
        String name = nouns[(i / 3) % nouns.length] + " " + String.format("%05d", i);
        int priceCents = 500 + (int) ((i * 37L) % 99_500);
        boolean active = i % 20 != 0; // every 20th product is hidden
        return Product.of(String.format("GEN-%05d", i), name, category, priceCents, active);
    }
}
