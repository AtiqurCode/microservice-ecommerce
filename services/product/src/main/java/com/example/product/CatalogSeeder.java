package com.example.product;

import java.math.BigDecimal;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class CatalogSeeder implements ApplicationRunner {

    private final CategoryRepository categories;
    private final ProductRepository products;

    public CatalogSeeder(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Category audio = category("Audio");
        Category wear = category("Wearables");
        Category home = category("Home");
        Category extras = category("Accessories");

        upsert(
                "Studio Headphones",
                "Closed-back cans with memory-foam cups and a fold-flat headband. Tuned for commuting and late-night mixing — isolation without the club-system bass.",
                "129.00",
                "159.00",
                4.8,
                214,
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1200&q=80",
                audio,
                "[{\"name\":\"Color\",\"options\":[\"Black\",\"Walnut\",\"Ivory\"]}]"
        );
        upsert(
                "Compact Speaker",
                "Pocket bluetooth speaker with a surprisingly wide stereo image. IPX4, 12-hour battery, and a lanyard loop so it actually leaves the house.",
                "49.00",
                null,
                4.6,
                98,
                "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=1200&q=80",
                audio
        );
        upsert(
                "Mechanical Keyboard",
                "Hot-swappable tactile switches, double-shot PBT keycaps, and a gasket mount that stays quiet on a shared desk. USB-C, Mac and Windows layouts included.",
                "89.00",
                "109.00",
                4.7,
                156,
                "https://images.unsplash.com/photo-1511467687858-23d96c32e4ae?auto=format&fit=crop&w=1200&q=80",
                audio
        );
        upsert(
                "Wireless Earbuds",
                "Stem-style buds with a secure fit and 6 + 24 hours of battery. Transparency mode for the platform, ANC for the train.",
                "79.00",
                "99.00",
                4.5,
                341,
                "https://images.unsplash.com/photo-1590658268037-6bf12165a8df?auto=format&fit=crop&w=1200&q=80",
                audio
        );
        upsert(
                "Everyday Watch",
                "Sunray dial, sapphire crystal, 40mm steel case. A three-hand watch you can wear with a hoodie or a jacket and not think about it.",
                "148.00",
                null,
                4.9,
                87,
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=1200&q=80",
                wear
        );
        upsert(
                "Canvas Sneakers",
                "Vulcanized gum sole, organic canvas upper, and a cushioned insole that survives a full day of walking. Unisex sizing.",
                "78.00",
                "88.00",
                4.6,
                203,
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=1200&q=80",
                wear,
                "[{\"name\":\"Size\",\"options\":[\"7\",\"8\",\"9\",\"10\",\"11\"]}]"
        );
        upsert(
                "Daypack",
                "A 20-liter pack with a padded 15\" laptop sleeve, hidden passport pocket, and a bottle holster that doesn’t dump water on your keys.",
                "68.00",
                null,
                4.7,
                129,
                "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=1200&q=80",
                wear
        );
        upsert(
                "Merino Crew",
                "18.5-micron merino, mid-weight knit. Temperature regulating, odor resistant, and cut to sit clean under a jacket.",
                "54.00",
                null,
                4.4,
                64,
                "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=1200&q=80",
                wear
        );
        upsert(
                "Desk Lamp",
                "Weighted base, linen shade, warm 2700K LED. Dims from task light to evening glow without a smart-home tax.",
                "42.00",
                "52.00",
                4.8,
                76,
                "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=1200&q=80",
                home
        );
        upsert(
                "Ceramic Mug",
                "12 oz stoneware with a pulled handle that actually fits four fingers. Dishwasher safe. Made to be the one you reach for first.",
                "16.00",
                null,
                4.9,
                412,
                "https://images.unsplash.com/photo-1514228742587-6b1558fcca3d?auto=format&fit=crop&w=1200&q=80",
                home
        );
        upsert(
                "Linen Throw",
                "Stonewashed European linen, 50 × 70. Gets softer every wash. Neutral enough for a sofa, heavy enough for a plane.",
                "62.00",
                "78.00",
                4.5,
                91,
                "https://images.unsplash.com/photo-1584100936595-c0654b55a2e2?auto=format&fit=crop&w=1200&q=80",
                home
        );
        upsert(
                "Oak Serving Board",
                "End-grain white oak with a juice groove and a food-safe oil finish. Big enough for a cheese course, small enough to store upright.",
                "38.00",
                null,
                4.6,
                55,
                "https://images.unsplash.com/photo-1604908176997-125f25cc6f3d?auto=format&fit=crop&w=1200&q=80",
                home
        );
        upsert(
                "Leather Card Holder",
                "Four-pocket full-grain leather sleeve. Forms to your cards in a week and patinas instead of peeling.",
                "32.00",
                null,
                4.7,
                188,
                "https://images.unsplash.com/photo-1627123424574-724758594e93?auto=format&fit=crop&w=1200&q=80",
                extras
        );
        upsert(
                "Steel Water Bottle",
                "18 oz double-wall insulated bottle. Keeps coffee hot through a morning and water cold through a commute. No logo wall.",
                "28.00",
                "34.00",
                4.6,
                267,
                "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=1200&q=80",
                extras
        );
        upsert(
                "Cable Kit",
                "Braided USB-C, a compact brick, and two magnetic clips. The desk-drawer problem, solved once.",
                "18.00",
                null,
                4.3,
                73,
                "https://images.unsplash.com/photo-1583394838336-acd977736f90?auto=format&fit=crop&w=1200&q=80",
                extras
        );
        upsert(
                "Wool Beanie",
                "Rib-knit merino beanie with a double cuff. Warm without the itch, and it doesn’t pill after two wears.",
                "24.00",
                "30.00",
                4.8,
                142,
                "https://images.unsplash.com/photo-1576871337622-98d48d1cf97b?auto=format&fit=crop&w=1200&q=80",
                extras
        );
        upsert(
                "Noise-Canceling Headphones",
                "Travel cans with hybrid ANC and a 30-hour battery. Collapses into the case without fighting the zipper.",
                "199.00",
                "249.00",
                4.7,
                188,
                "https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=1200&q=80",
                audio
        );
        upsert(
                "Portable DAC",
                "USB-C dongle DAC that actually drives the Studio Headphones. No app, no EQ gimmicks.",
                "39.00",
                null,
                4.4,
                61,
                "https://images.unsplash.com/photo-1558089687-f282ffcbc126?auto=format&fit=crop&w=1200&q=80",
                audio
        );
        upsert(
                "Running Watch",
                "GPS, optical HR, 11-day battery. A training watch that still looks like a watch.",
                "179.00",
                "219.00",
                4.5,
                94,
                "https://images.unsplash.com/photo-1522312346375-d1a52e2b99b3?auto=format&fit=crop&w=1200&q=80",
                wear
        );
        upsert(
                "Leather Belt",
                "1.25\" full-grain belt with a brushed buckle. Cut to length, not a novelty size chart.",
                "44.00",
                null,
                4.6,
                77,
                "https://images.unsplash.com/photo-1624222247344-550fb60583d5?auto=format&fit=crop&w=1200&q=80",
                wear
        );
        upsert(
                "Stoneware Bowl",
                "8-inch serving bowl. Microwave and dishwasher safe. The one that stays on the table.",
                "22.00",
                null,
                4.8,
                119,
                "https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=1200&q=80",
                home
        );
        upsert(
                "Cotton Duvet Cover",
                "Percale, 300-thread, king/queen. Crisp on night one, softer by week three.",
                "88.00",
                "110.00",
                4.5,
                52,
                "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1200&q=80",
                home
        );
        upsert(
                "Sunglasses",
                "Acetate frames, polarized lenses, a case that fits a jacket pocket. Medium fit.",
                "72.00",
                "90.00",
                4.6,
                133,
                "https://images.unsplash.com/photo-1572635196237-14b3f2816f13?auto=format&fit=crop&w=1200&q=80",
                extras
        );
        upsert(
                "Travel Adapter",
                "US/EU/UK in one brick, two USB-C ports. The thing you forget until the hotel outlet laughs at you.",
                "26.00",
                null,
                4.3,
                48,
                "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?auto=format&fit=crop&w=1200&q=80",
                extras
        );
    }

    private Category category(String name) {
        return categories.findByName(name).orElseGet(() -> categories.save(new Category(name)));
    }

    private void upsert(
            String name,
            String description,
            String price,
            String compareAt,
            double rating,
            int reviews,
            String imageUrl,
            Category category
    ) {
        upsert(name, description, price, compareAt, rating, reviews, imageUrl, category, "[]");
    }

    private void upsert(
            String name,
            String description,
            String price,
            String compareAt,
            double rating,
            int reviews,
            String imageUrl,
            Category category,
            String variants
    ) {
        Product product = products.findByName(name).orElseGet(() -> new Product(name, description, new BigDecimal(price), imageUrl, category));
        product.setDescription(description);
        product.setPrice(new BigDecimal(price));
        product.setImageUrl(imageUrl);
        product.setCompareAtPrice(compareAt == null ? null : new BigDecimal(compareAt));
        product.setRating(rating);
        product.setReviewCount(reviews);
        product.setCategory(category);
        product.setVariants(variants);
        products.save(product);
    }
}
