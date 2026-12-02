
package com.server.server.config;

import com.server.server.entity.Category;
import com.server.server.entity.Product;
import com.server.server.entity.ProductAttribute;
import com.server.server.entity.ProductAttributeValue;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Component
@RequiredArgsConstructor
public class ProductSeeder implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    private final Map<String, Category> categories = new HashMap<>();
    private final Map<String, ProductAttribute> attributes = new HashMap<>();

    @Override
    @Transactional
    public void run(String... args) {
        seedCategories();
        seedAttributes();
        seedProducts();

        entityManager.flush();

        System.out.println("Product seeding completed!");
    }

    // --------------------------------------------------
    // CATEGORIES
    // --------------------------------------------------

    private void seedCategories() {
        Category electronics = getOrCreateCategory(
                "Electronics", "electronics", null, 1
        );

        getOrCreateCategory("Smartphones", "smartphones", electronics, 2);
        getOrCreateCategory("Laptops", "laptops", electronics, 2);
        getOrCreateCategory("Headphones", "headphones", electronics, 2);
        getOrCreateCategory("Smartwatches", "smartwatches", electronics, 2);
        getOrCreateCategory("Gaming", "gaming", electronics, 2);
        getOrCreateCategory("Accessories", "accessories", electronics, 2);
        getOrCreateCategory("Monitors", "monitors", electronics, 2);

        Category home = getOrCreateCategory(
                "Home & Kitchen", "home-kitchen", null, 1
        );

        getOrCreateCategory("Kitchen Appliances", "kitchen-appliances", home, 2);
    }

    private Category getOrCreateCategory(
            String name,
            String code,
            Category parent,
            int level
    ) {
        String parentCondition = parent == null
                ? "c.parent IS NULL"
                : "c.parent.id = :parentId";

        var query = entityManager.createQuery(
                "SELECT c FROM Category c WHERE c.name = :name AND "
                        + parentCondition,
                Category.class
        );

        query.setParameter("name", name);

        if (parent != null) {
            query.setParameter("parentId", parent.getId());
        }

        List<Category> result = query.getResultList();

        if (!result.isEmpty()) {
            Category existing = result.get(0);
            categories.put(name, existing);
            return existing;
        }

        Category category = new Category();
        category.setName(name);
        category.setCode(code);
        category.setParent(parent);
        category.setLevel(level);

        if (parent != null) {
            parent.getChildren()
                    .add(category);
        }

        entityManager.persist(category);
        entityManager.flush();

        categories.put(name, category);
        return category;
    }

    // --------------------------------------------------
    // PRODUCT ATTRIBUTES
    // --------------------------------------------------

    private void seedAttributes() {
        for (String name : List.of(
                "Brand",
                "Model",
                "RAM",
                "Storage",
                "Processor",
                "Display",
                "Battery",
                "Camera",
                "Connectivity",
                "Color",
                "Operating System",
                "Resolution",
                "Power",
                "Material",
                "Capacity"
        )) {
            attributes.put(name, getOrCreateAttribute(name));
        }
    }

    private ProductAttribute getOrCreateAttribute(String name) {
        List<ProductAttribute> result = entityManager.createQuery(
                        "SELECT a FROM ProductAttribute a WHERE a.name = :name",
                        ProductAttribute.class
                )
                .setParameter("name", name)
                .getResultList();

        if (!result.isEmpty()) {
            return result.get(0);
        }

        ProductAttribute attribute = ProductAttribute.builder()
                .name(name)
                .values(new HashSet<>())
                .build();

        entityManager.persist(attribute);
        entityManager.flush();

        return attribute;
    }

    // --------------------------------------------------
    // PRODUCTS
    // --------------------------------------------------

    private void seedProducts() {
        List<ProductSeed> products = getProducts();

        for (ProductSeed seed : products) {
            // Prevent duplicate products when the application restarts
            Long count = entityManager.createQuery(
                            "SELECT COUNT(p) FROM Product p WHERE p.name = :name",
                            Long.class
                    )
                    .setParameter("name", seed.name())
                    .getSingleResult();

            if (count > 0) {
                continue;
            }

            Product product = new Product();

            product.setName(seed.name());
            product.setDescription(seed.description());
            product.setImageUrls(List.of(seed.imageUrl()));
            product.setStockQuantity(seed.stock());
            product.setNumRatings(0);
            product.setMrpPrice(new BigDecimal(seed.price()));
            product.setDiscount(new BigDecimal(seed.discount()));
            product.setCategory(categories.get(seed.category()));

            Set<ProductAttributeValue> values = new HashSet<>();

            for (var entry : seed.specifications()
                    .entrySet()) {
                ProductAttribute attribute = attributes.get(entry.getKey());
                if (attribute == null) {
                    throw new IllegalStateException(
                            "Product attribute not registered: " + entry.getKey()
                    );
                }
                ProductAttributeValue attributeValue =
                        getOrCreateAttributeValue(attribute, entry.getValue());

                values.add(attributeValue);
            }

            product.setProductAttributeValues(values);

            entityManager.persist(product);
        }

        entityManager.flush();
    }

    private ProductAttributeValue getOrCreateAttributeValue(
            ProductAttribute attribute,
            String value
    ) {
        List<ProductAttributeValue> result = entityManager.createQuery(
                        """
                                SELECT v FROM ProductAttributeValue v
                                WHERE v.productAttribute.id = :attributeId
                                AND v.value = :value
                                """,
                        ProductAttributeValue.class
                )
                .setParameter("attributeId", attribute.getId())
                .setParameter("value", value)
                .getResultList();

        if (!result.isEmpty()) {
            return result.get(0);
        }

        ProductAttributeValue newValue = ProductAttributeValue.builder()
                .productAttribute(attribute)
                .value(value)
                .build();

        entityManager.persist(newValue);
        entityManager.flush();

        return newValue;
    }

    private record ProductSeed(
            String name,
            String description,
            String price,
            String discount,
            int stock,
            String category,
            String imageUrl,
            Map<String, String> specifications
    ) {
    }

    private ProductSeed p(
            String name,
            String description,
            String price,
            String discount,
            int stock,
            String category,
            String imageUrl,
            Map<String, String> specifications
    ) {
        return new ProductSeed(
                name, description, price, discount,
                stock, category, imageUrl, specifications
        );
    }

    private List<ProductSeed> getProducts() {
        return List.of(

                // SMARTPHONES (6)

                p("Apple iPhone 16",
                        "Apple iPhone 16 with A18 chip, advanced dual-camera system and Super Retina XDR display.",
                        "79900", "5", 25, "Smartphones",
                        "https://images.unsplash.com/photo-1592750475338-74b7b21085ab",
                        Map.of("Brand", "Apple", "RAM", "8GB", "Storage", "128GB",
                                "Display", "6.1 inch", "Camera", "48MP",
                                "Operating System", "iOS")),

                p("Samsung Galaxy S25",
                        "Samsung flagship smartphone with Galaxy AI, Dynamic AMOLED display and advanced cameras.",
                        "80999", "8", 30, "Smartphones",
                        "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9",
                        Map.of("Brand", "Samsung", "RAM", "12GB", "Storage", "256GB",
                                "Display", "6.2 inch", "Camera", "50MP",
                                "Operating System", "Android")),

                p("OnePlus 13",
                        "Premium OnePlus smartphone featuring Snapdragon performance and a high-refresh-rate AMOLED display.",
                        "69999", "10", 20, "Smartphones",
                        "https://images.unsplash.com/photo-1598327105666-5b89351aff97",
                        Map.of("Brand", "OnePlus", "RAM", "12GB", "Storage", "256GB",
                                "Display", "6.82 inch", "Processor", "Snapdragon 8 Elite",
                                "Operating System", "Android")),

                p("Google Pixel 9",
                        "Google Pixel smartphone with Tensor processing, computational photography and integrated AI features.",
                        "74999", "7", 18, "Smartphones",
                        "https://images.unsplash.com/photo-1592899677977-9c10ca588bbd",
                        Map.of("Brand", "Google", "RAM", "12GB", "Storage", "256GB",
                                "Display", "6.3 inch", "Camera", "50MP",
                                "Operating System", "Android")),

                p("Nothing Phone 3",
                        "Distinctive smartphone with transparent-inspired design and Nothing OS experience.",
                        "49999", "5", 22, "Smartphones",
                        "https://images.unsplash.com/photo-1598327105666-5b89351aff97",
                        Map.of("Brand", "Nothing", "RAM", "12GB", "Storage", "256GB",
                                "Display", "6.7 inch", "Connectivity", "5G")),

                p("Xiaomi 14",
                        "Xiaomi flagship smartphone with Leica-inspired camera experience and powerful performance.",
                        "59999", "12", 27, "Smartphones",
                        "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9",
                        Map.of("Brand", "Xiaomi", "RAM", "12GB", "Storage", "512GB",
                                "Display", "6.36 inch", "Connectivity", "5G")),

                // LAPTOPS (5)

                p("Apple MacBook Air M3",
                        "Lightweight Apple laptop powered by the M3 chip with a Liquid Retina display.",
                        "114900", "8", 12, "Laptops",
                        "https://images.unsplash.com/photo-1517336714731-489689fd1ca8",
                        Map.of("Brand", "Apple", "RAM", "8GB", "Storage", "256GB",
                                "Processor", "Apple M3", "Display", "13.6 inch",
                                "Operating System", "macOS")),

                p("Dell XPS 14",
                        "Premium Dell laptop designed for productivity with a high-resolution display.",
                        "149999", "10", 10, "Laptops",
                        "https://images.unsplash.com/photo-1496181133206-80ce9b88a853",
                        Map.of("Brand", "Dell", "RAM", "16GB", "Storage", "512GB",
                                "Processor", "Intel Core Ultra 7", "Display", "14 inch",
                                "Operating System", "Windows 11")),

                p("ASUS ROG Zephyrus G14",
                        "Compact gaming laptop with dedicated graphics and high-performance processing.",
                        "159999", "7", 8, "Laptops",
                        "https://images.unsplash.com/photo-1593642632823-8f785ba67e45",
                        Map.of("Brand", "ASUS", "RAM", "16GB", "Storage", "1TB",
                                "Processor", "AMD Ryzen 9", "Display", "14 inch",
                                "Operating System", "Windows 11")),

                p("Lenovo IdeaPad Slim 5",
                        "Everyday productivity laptop with a modern processor and slim portable design.",
                        "74990", "12", 16, "Laptops",
                        "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed",
                        Map.of("Brand", "Lenovo", "RAM", "16GB", "Storage", "512GB",
                                "Processor", "AMD Ryzen 7", "Display", "14 inch",
                                "Operating System", "Windows 11")),

                p("HP Pavilion Plus 14",
                        "Versatile HP laptop with a vibrant display for work, study and entertainment.",
                        "89990", "10", 14, "Laptops",
                        "https://images.unsplash.com/photo-1496181133206-80ce9b88a853",
                        Map.of("Brand", "HP", "RAM", "16GB", "Storage", "512GB",
                                "Processor", "Intel Core Ultra 5", "Display", "14 inch",
                                "Operating System", "Windows 11")),

                // HEADPHONES (5)

                p("Sony WH-1000XM5",
                        "Wireless noise-cancelling headphones with premium sound and long battery life.",
                        "29990", "15", 35, "Headphones",
                        "https://images.unsplash.com/photo-1505740420928-5e560c06d30e",
                        Map.of("Brand", "Sony", "Connectivity", "Bluetooth",
                                "Battery", "30 hours", "Color", "Black")),

                p("Apple AirPods Pro 2",
                        "Wireless earbuds with active noise cancellation and spatial audio.",
                        "24900", "8", 30, "Headphones",
                        "https://images.unsplash.com/photo-1606220945770-b5b6c2c55bf1",
                        Map.of("Brand", "Apple", "Connectivity", "Bluetooth",
                                "Battery", "6 hours", "Color", "White")),

                p("Bose QuietComfort Ultra",
                        "Premium over-ear headphones with immersive audio and noise cancellation.",
                        "35900", "10", 15, "Headphones",
                        "https://images.unsplash.com/photo-1546435770-a3e426bf472b",
                        Map.of("Brand", "Bose", "Connectivity", "Bluetooth",
                                "Battery", "24 hours", "Color", "Black")),

                p("JBL Tune 770NC",
                        "Wireless adaptive noise-cancelling headphones with powerful JBL sound.",
                        "7999", "15", 40, "Headphones",
                        "https://images.unsplash.com/photo-1484704849700-f032a568e944",
                        Map.of("Brand", "JBL", "Connectivity", "Bluetooth",
                                "Battery", "70 hours", "Color", "Blue")),

                p("Sennheiser Momentum 4",
                        "Wireless headphones featuring high-quality audio and extended battery life.",
                        "27990", "12", 18, "Headphones",
                        "https://images.unsplash.com/photo-1546435770-a3e426bf472b",
                        Map.of("Brand", "Sennheiser", "Connectivity", "Bluetooth",
                                "Battery", "60 hours", "Color", "Black")),

                // SMARTWATCHES (4)

                p("Apple Watch Series 10",
                        "Apple smartwatch with health tracking, fitness features and a bright display.",
                        "46900", "5", 20, "Smartwatches",
                        "https://images.unsplash.com/photo-1523275335684-37898b6baf30",
                        Map.of("Brand", "Apple", "Display", "42mm",
                                "Connectivity", "Bluetooth", "Color", "Silver")),

                p("Samsung Galaxy Watch 7",
                        "Smartwatch with fitness tracking, sleep monitoring and Wear OS features.",
                        "29999", "10", 24, "Smartwatches",
                        "https://images.unsplash.com/photo-1508685096489-7aacd43bd3b1",
                        Map.of("Brand", "Samsung", "Display", "44mm",
                                "Connectivity", "Bluetooth", "Color", "Green")),

                p("Garmin Forerunner 265",
                        "GPS running smartwatch with training metrics and fitness tracking.",
                        "41990", "8", 12, "Smartwatches",
                        "https://images.unsplash.com/photo-1508685096489-7aacd43bd3b1",
                        Map.of("Brand", "Garmin", "Display", "1.3 inch",
                                "Connectivity", "GPS", "Battery", "13 days")),

                p("Amazfit Balance",
                        "Smartwatch with health insights, activity tracking and long battery life.",
                        "24999", "15", 20, "Smartwatches",
                        "https://images.unsplash.com/photo-1523275335684-37898b6baf30",
                        Map.of("Brand", "Amazfit", "Display", "1.5 inch",
                                "Connectivity", "Bluetooth", "Battery", "14 days")),

                // GAMING (5)

                p("Sony PlayStation 5 Slim",
                        "Sony PlayStation console with fast SSD loading and immersive gaming experiences.",
                        "54990", "5", 15, "Gaming",
                        "https://images.unsplash.com/photo-1606813907291-d86efa9b94db",
                        Map.of("Brand", "Sony", "Storage", "1TB",
                                "Connectivity", "Wi-Fi", "Color", "White")),

                p("Xbox Series X",
                        "Microsoft gaming console built for high-performance 4K gaming.",
                        "52990", "7", 12, "Gaming",
                        "https://images.unsplash.com/photo-1621259182978-fbf93132d53d",
                        Map.of("Brand", "Microsoft", "Storage", "1TB",
                                "Resolution", "4K", "Color", "Black")),

                p("Nintendo Switch OLED",
                        "Portable gaming console with a vibrant OLED screen and detachable controllers.",
                        "31990", "8", 18, "Gaming",
                        "https://images.unsplash.com/photo-1578303512597-81e6cc155b3e",
                        Map.of("Brand", "Nintendo", "Display", "7 inch",
                                "Storage", "64GB", "Color", "White")),

                p("Logitech G Pro X Superlight 2",
                        "Lightweight wireless gaming mouse designed for competitive gaming.",
                        "14995", "10", 25, "Gaming",
                        "https://images.unsplash.com/photo-1527814050087-3793815479db",
                        Map.of("Brand", "Logitech", "Connectivity", "Wireless",
                                "Color", "Black", "Material", "Plastic")),

                p("Razer BlackWidow V4",
                        "Mechanical gaming keyboard with customizable RGB lighting.",
                        "16999", "12", 20, "Gaming",
                        "https://images.unsplash.com/photo-1595225476474-87563907a212",
                        Map.of("Brand", "Razer", "Connectivity", "Wired",
                                "Color", "Black", "Material", "Aluminium")),

                // ACCESSORIES (5)

                p("Anker 737 Power Bank",
                        "High-capacity portable charger with fast charging support for compatible devices.",
                        "11999", "10", 30, "Accessories",
                        "https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5",
                        Map.of("Brand", "Anker", "Battery", "24000mAh",
                                "Power", "140W", "Color", "Black")),

                p("Samsung T7 Portable SSD",
                        "Compact portable solid-state drive for fast file transfers and backups.",
                        "9999", "15", 28, "Accessories",
                        "https://images.unsplash.com/photo-1597872200969-2b65d56bd16b",
                        Map.of("Brand", "Samsung", "Storage", "1TB",
                                "Connectivity", "USB-C", "Color", "Blue")),

                p("Logitech MX Master 3S",
                        "Ergonomic wireless mouse designed for productivity and precision.",
                        "9995", "12", 32, "Accessories",
                        "https://images.unsplash.com/photo-1527814050087-3793815479db",
                        Map.of("Brand", "Logitech", "Connectivity", "Bluetooth",
                                "Color", "Graphite", "Material", "Plastic")),

                p("Apple 35W Dual USB-C Adapter",
                        "Compact dual-port USB-C power adapter for charging compatible Apple devices.",
                        "5800", "5", 25, "Accessories",
                        "https://images.unsplash.com/photo-1583394838336-acd977736f90",
                        Map.of("Brand", "Apple", "Power", "35W",
                                "Connectivity", "USB-C", "Color", "White")),

                p("Belkin 3-in-1 Wireless Charger",
                        "Wireless charging station designed for compatible phones, watches and earbuds.",
                        "12999", "10", 15, "Accessories",
                        "https://images.unsplash.com/photo-1601972599720-36938d4ecd31",
                        Map.of("Brand", "Belkin", "Power", "15W",
                                "Connectivity", "Wireless", "Color", "White")),

                // MONITORS (5)

                p("LG UltraGear 27GP850",
                        "27-inch gaming monitor with QHD resolution and a high refresh rate.",
                        "32999", "12", 12, "Monitors",
                        "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf",
                        Map.of("Brand", "LG", "Display", "27 inch",
                                "Resolution", "2560x1440", "Connectivity", "HDMI")),

                p("Samsung Odyssey G5",
                        "Curved gaming monitor with immersive visuals and high refresh rate.",
                        "27999", "10", 14, "Monitors",
                        "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf",
                        Map.of("Brand", "Samsung", "Display", "32 inch",
                                "Resolution", "2560x1440", "Connectivity", "DisplayPort")),

                p("Dell UltraSharp U2723QE",
                        "Professional 4K monitor with accurate colors and USB-C connectivity.",
                        "49999", "8", 9, "Monitors",
                        "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf",
                        Map.of("Brand", "Dell", "Display", "27 inch",
                                "Resolution", "3840x2160", "Connectivity", "USB-C")),

                p("ASUS ProArt PA278QV",
                        "Color-accurate professional monitor for creative work and productivity.",
                        "31999", "10", 10, "Monitors",
                        "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf",
                        Map.of("Brand", "ASUS", "Display", "27 inch",
                                "Resolution", "2560x1440", "Connectivity", "HDMI")),

                p("Acer Nitro VG240Y",
                        "Affordable gaming monitor with a fast IPS panel and smooth visuals.",
                        "11999", "15", 20, "Monitors",
                        "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf",
                        Map.of("Brand", "Acer", "Display", "24 inch",
                                "Resolution", "1920x1080", "Connectivity", "HDMI")),

                // HOME & KITCHEN (5)

                p("Philips Air Fryer HD9252",
                        "Digital air fryer designed for convenient cooking with rapid hot-air circulation.",
                        "9999", "15", 18, "Kitchen Appliances",
                        "https://images.unsplash.com/photo-1585515320310-259814833e62",
                        Map.of("Brand", "Philips", "Power", "1400W",
                                "Capacity", "4.1L", "Color", "Black")),

                p("Dyson V12 Detect Slim",
                        "Cordless vacuum cleaner with laser dust detection and powerful suction.",
                        "54900", "8", 7, "Home & Kitchen",
                        "https://images.unsplash.com/photo-1558317374-067fb5f30001",
                        Map.of("Brand", "Dyson", "Battery", "60 minutes",
                                "Power", "150AW", "Color", "Yellow")),

                p("Prestige Iris Mixer Grinder",
                        "Multi-purpose mixer grinder with multiple jars for everyday kitchen use.",
                        "4999", "12", 25, "Kitchen Appliances",
                        "https://images.unsplash.com/photo-1570222094114-d054a817e56b",
                        Map.of("Brand", "Prestige", "Power", "750W",
                                "Color", "Black", "Material", "Stainless Steel")),

                p("Bajaj Majesty KTX 9 Electric Kettle",
                        "Electric kettle with stainless steel construction for everyday hot beverages.",
                        "1899", "10", 35, "Kitchen Appliances",
                        "https://images.unsplash.com/photo-1594213114663-d94db9b17195",
                        Map.of("Brand", "Bajaj", "Power", "1500W",
                                "Capacity", "1.7L", "Material", "Stainless Steel")),

                p("AGARO Imperial Coffee Maker",
                        "Home coffee maker designed for convenient brewing and everyday use.",
                        "3999", "10", 16, "Kitchen Appliances",
                        "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085",
                        Map.of("Brand", "AGARO", "Power", "900W",
                                "Capacity", "1.5L", "Color", "Black"))
        );
    }
}
