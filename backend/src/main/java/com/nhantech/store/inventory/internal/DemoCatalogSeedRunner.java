package com.nhantech.store.inventory.internal;

import com.nhantech.store.catalog.CatalogAdminService;
import com.nhantech.store.catalog.CatalogDtos.BrandDto;
import com.nhantech.store.catalog.CatalogDtos.BrandRequest;
import com.nhantech.store.catalog.CatalogDtos.CategoryDto;
import com.nhantech.store.catalog.CatalogDtos.CategoryRequest;
import com.nhantech.store.catalog.CatalogDtos.CreateVariantRequest;
import com.nhantech.store.catalog.CatalogDtos.ProductDetailDto;
import com.nhantech.store.catalog.CatalogDtos.ProductSummaryDto;
import com.nhantech.store.catalog.CatalogDtos.ProductVariantDto;
import com.nhantech.store.catalog.CatalogDtos.SaveProductRequest;
import com.nhantech.store.catalog.ProductStatus;
import com.nhantech.store.inventory.InventoryDtos.AdjustStockRequest;
import com.nhantech.store.inventory.InventoryService;
import com.nhantech.store.inventory.MovementType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * Seeds sample catalog products, images, variants, and initial warehouse stock for dev/demo (P2-11).
 */
@Component
class DemoCatalogSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoCatalogSeedRunner.class);

    private static final Map<String, String> DEMO_IMAGES_BY_SLUG = Map.ofEntries(
        Map.entry("iphone-16-pro-max", "/demo-products/iphone-16-pro-max.jpg"),
        Map.entry("iphone-16", "/demo-products/iphone-16.jpg"),
        Map.entry("samsung-galaxy-s25-ultra", "/demo-products/samsung-galaxy-s25-ultra.jpg"),
        Map.entry("samsung-galaxy-z-flip6", "/demo-products/samsung-galaxy-z-flip6.jpg"),
        Map.entry("xiaomi-15", "/demo-products/xiaomi-15.jpg"),
        Map.entry("redmi-note-14-pro-5g", "/demo-products/redmi-note-14-pro-5g.jpg"),
        Map.entry("ipad-air-m3-11-inch", "/demo-products/ipad-air-m3-11-inch.jpg"),
        Map.entry("samsung-galaxy-tab-s10", "/demo-products/samsung-galaxy-tab-s10.jpg"),
        Map.entry("airpods-pro-2-usb-c", "/demo-products/airpods-pro-2-usb-c.jpg"),
        Map.entry("sony-wh-1000xm5", "/demo-products/sony-wh-1000xm5.jpg"),
        Map.entry("samsung-galaxy-buds3-pro", "/demo-products/samsung-galaxy-buds3-pro.jpg"),
        Map.entry("sac-nhanh-anker-nano-ii-65w", "/demo-products/sac-nhanh-anker-nano-ii-65w.jpg"),
        Map.entry("pin-du-phong-anker-zolo-20000mah", "/demo-products/pin-du-phong-anker-zolo-20000mah.jpg"),
        Map.entry("cu-sac-apple-20w-usb-c-chinh-hang", "/demo-products/cu-sac-apple-20w-usb-c-chinh-hang.jpg"),
        Map.entry("op-lung-magsafe-iphone-16-pro-max", "/demo-products/op-lung-magsafe-iphone-16-pro-max.jpg")
    );

    private final CatalogAdminService catalogAdminService;
    private final InventoryService inventoryService;
    private final boolean enabled;

    DemoCatalogSeedRunner(
        CatalogAdminService catalogAdminService,
        InventoryService inventoryService,
        @Value("${app.seed.catalog-enabled:true}") boolean enabled
    ) {
        this.catalogAdminService = catalogAdminService;
        this.inventoryService = inventoryService;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (!catalogAdminService.listBrands().isEmpty()) {
            backfillMissingDemoImages();
            return;
        }

        BrandDto apple = catalogAdminService.createBrand(new BrandRequest("Apple", "apple", "Thiết bị Apple chính hãng", true), "127.0.0.1");
        BrandDto samsung = catalogAdminService.createBrand(new BrandRequest("Samsung", "samsung", "Điện thoại và phụ kiện Samsung", true), "127.0.0.1");
        BrandDto xiaomi = catalogAdminService.createBrand(new BrandRequest("Xiaomi", "xiaomi", "Hệ sinh thái thông minh Xiaomi", true), "127.0.0.1");
        BrandDto anker = catalogAdminService.createBrand(new BrandRequest("Anker", "anker", "Phụ kiện sạc cáp cao cấp", true), "127.0.0.1");
        BrandDto sony = catalogAdminService.createBrand(new BrandRequest("Sony", "sony", "Âm thanh và thiết bị Sony", true), "127.0.0.1");

        CategoryDto phones = catalogAdminService.createCategory(new CategoryRequest(null, "Điện thoại", "dien-thoai", "Smartphone mới nhất", true), "127.0.0.1");
        CategoryDto tablets = catalogAdminService.createCategory(new CategoryRequest(null, "Máy tính bảng", "may-tinh-bang", "Tablet học tập và làm việc", true), "127.0.0.1");
        CategoryDto audio = catalogAdminService.createCategory(new CategoryRequest(null, "Tai nghe & Âm thanh", "tai-nghe-am-thanh", "Tai nghe không dây, loa di động", true), "127.0.0.1");
        CategoryDto accessories = catalogAdminService.createCategory(new CategoryRequest(null, "Sạc, Cáp & Phụ kiện", "sac-cap-phu-kien", "Củ sạc nhanh, pin dự phòng, ốp lưng", true), "127.0.0.1");

        seedProduct(apple.id(), phones.id(), "iPhone 16 Pro Max", "Flagship chip A18 Pro, camera 48MP",
            "{\"Chip\":\"A18 Pro\",\"Màn hình\":\"6.9 inch Super Retina XDR\",\"Pin\":\"4685 mAh\"}",
            List.of(
                new VariantSpec("IP16PM-256-TITAN", "256GB - Titan Sa Mạc", "{\"Dung lượng\":\"256GB\",\"Màu\":\"Titan Sa Mạc\"}", 33990000, 34990000, 25),
                new VariantSpec("IP16PM-512-BLACK", "512GB - Titan Đen", "{\"Dung lượng\":\"512GB\",\"Màu\":\"Titan Đen\"}", 39990000, 40990000, 15)
            ));

        seedProduct(apple.id(), phones.id(), "iPhone 16", "Thiết kế mới với Camera Control",
            "{\"Chip\":\"A18\",\"Màn hình\":\"6.1 inch OLED\"}",
            List.of(
                new VariantSpec("IP16-128-BLUE", "128GB - Xanh Lưu Ly", "{\"Dung lượng\":\"128GB\",\"Màu\":\"Xanh Lưu Ly\"}", 21990000, 22990000, 30),
                new VariantSpec("IP16-256-PINK", "256GB - Hồng", "{\"Dung lượng\":\"256GB\",\"Màu\":\"Hồng\"}", 24990000, 25990000, 20)
            ));

        seedProduct(samsung.id(), phones.id(), "Samsung Galaxy S25 Ultra", "Galaxy AI thế hệ mới, bút S-Pen",
            "{\"Chip\":\"Snapdragon 8 Elite\",\"Camera\":\"200MP\"}",
            List.of(
                new VariantSpec("S25U-256-SILVER", "256GB - Bạc Titan", "{\"Dung lượng\":\"256GB\",\"Màu\":\"Bạc Titan\"}", 31990000, 33990000, 22),
                new VariantSpec("S25U-512-GRAY", "512GB - Xám Titan", "{\"Dung lượng\":\"512GB\",\"Màu\":\"Xám Titan\"}", 35490000, 37490000, 14)
            ));

        seedProduct(samsung.id(), phones.id(), "Samsung Galaxy Z Flip6", "Điện thoại gập nhỏ gọn thời trang",
            "{\"Chip\":\"Snapdragon 8 Gen 3\",\"Màn hình\":\"6.7 inch Dynamic AMOLED 2X\"}",
            List.of(
                new VariantSpec("ZF6-256-MINT", "256GB - Xanh Mint", "{\"Dung lượng\":\"256GB\",\"Màu\":\"Xanh Mint\"}", 23990000, 26990000, 16)
            ));

        seedProduct(xiaomi.id(), phones.id(), "Xiaomi 15", "Ống kính Leica Summilux nhỏ gọn",
            "{\"Chip\":\"Snapdragon 8 Elite\",\"Sạc nhanh\":\"90W\"}",
            List.of(
                new VariantSpec("XM15-256-GREEN", "12GB/256GB - Xanh", "{\"RAM\":\"12GB\",\"Dung lượng\":\"256GB\"}", 19990000, 21990000, 28),
                new VariantSpec("XM15-512-WHITE", "12GB/512GB - Trắng", "{\"RAM\":\"12GB\",\"Dung lượng\":\"512GB\"}", 22490000, 23990000, 12)
            ));

        seedProduct(xiaomi.id(), phones.id(), "Redmi Note 14 Pro 5G", "Tầm trung camera 200MP chống rung OIS",
            "{\"Pin\":\"5110 mAh\",\"Sạc\":\"45W\"}",
            List.of(
                new VariantSpec("RN14P-256-BLK", "8GB/256GB - Đen", "{\"RAM\":\"8GB\",\"Dung lượng\":\"256GB\"}", 8990000, 9490000, 45)
            ));

        seedProduct(apple.id(), tablets.id(), "iPad Air M3 11 inch", "Hiệu năng chip M3 mạnh mẽ cho học tập",
            "{\"Chip\":\"Apple M3\",\"Màn hình\":\"11 inch Liquid Retina\"}",
            List.of(
                new VariantSpec("IPADAIR-128-WIFI", "128GB Wi-Fi - Xám", "{\"Kết nối\":\"Wi-Fi\",\"Dung lượng\":\"128GB\"}", 16490000, 16990000, 20),
                new VariantSpec("IPADAIR-256-5G", "256GB 5G - Xanh", "{\"Kết nối\":\"5G\",\"Dung lượng\":\"256GB\"}", 21490000, 22490000, 10)
            ));

        seedProduct(samsung.id(), tablets.id(), "Samsung Galaxy Tab S10+", "Màn hình lớn 12.4 inch kèm S-Pen",
            "{\"Màn hình\":\"12.4 inch AMOLED\",\"Pin\":\"10090 mAh\"}",
            List.of(
                new VariantSpec("TABS10P-256-GRY", "256GB - Xám Moonstone", "{\"Dung lượng\":\"256GB\"}", 24990000, 25990000, 14)
            ));

        seedProduct(apple.id(), audio.id(), "AirPods Pro 2 USB-C", "Chống ồn chủ động ANC, âm thanh không gian",
            "{\"Chuẩn sạc\":\"USB-C\",\"Chống nước\":\"IP54\"}",
            List.of(
                new VariantSpec("APP2-USBC-WHT", "Bản USB-C - Trắng", "{\"Màu\":\"Trắng\"}", 5790000, 6190000, 40)
            ));

        seedProduct(sony.id(), audio.id(), "Sony WH-1000XM5", "Tai nghe chụp tai chống ồn hàng đầu",
            "{\"Pin\":\"30 giờ\",\"Bluetooth\":\"5.2\"}",
            List.of(
                new VariantSpec("XM5-BLK", "Đen nhám", "{\"Màu\":\"Đen\"}", 7490000, 8490000, 18),
                new VariantSpec("XM5-SLV", "Bạc Platinum", "{\"Màu\":\"Bạc\"}", 7490000, 8490000, 12)
            ));

        seedProduct(samsung.id(), audio.id(), "Samsung Galaxy Buds3 Pro", "Thiết kế Blade Lights, Hi-Fi 24bit",
            "{\"Chống nước\":\"IP57\",\"ANC\":\"Có\"}",
            List.of(
                new VariantSpec("BUDS3P-SLV", "Bạc", "{\"Màu\":\"Bạc\"}", 4690000, 5490000, 24)
            ));

        seedProduct(anker.id(), accessories.id(), "Sạc nhanh Anker Nano II 65W", "Công nghệ GaN II siêu nhỏ gọn, 3 cổng",
            "{\"Công suất\":\"65W\",\"Cổng\":\"2 USB-C + 1 USB-A\"}",
            List.of(
                new VariantSpec("ANK-65W-BLK", "65W - Đen", "{\"Công suất\":\"65W\",\"Màu\":\"Đen\"}", 890000, 1050000, 60)
            ));

        seedProduct(anker.id(), accessories.id(), "Pin dự phòng Anker Zolo 20000mAh", "Tích hợp cáp USB-C sạc nhanh 30W",
            "{\"Dung lượng\":\"20000 mAh\",\"Công suất\":\"30W\"}",
            List.of(
                new VariantSpec("ANK-ZOLO-20K", "20.000mAh - Đen", "{\"Màu\":\"Đen\"}", 950000, 1150000, 50)
            ));

        seedProduct(apple.id(), accessories.id(), "Củ sạc Apple 20W USB-C Chính hãng", "Tương thích iPhone, iPad chính hãng VN/A",
            "{\"Công suất\":\"20W\",\"Cổng\":\"USB-C\"}",
            List.of(
                new VariantSpec("APL-20W-VNA", "20W USB-C - Trắng", "{\"Màu\":\"Trắng\"}", 490000, 590000, 80)
            ));

        seedProduct(apple.id(), accessories.id(), "Ốp lưng MagSafe iPhone 16 Pro Max", "Silicon cao cấp hỗ trợ sạc không dây MagSafe",
            "{\"Chất liệu\":\"Silicone\",\"Hỗ trợ\":\"MagSafe\"}",
            List.of(
                new VariantSpec("CASE-16PM-BLK", "Đen", "{\"Màu\":\"Đen\"}", 1190000, 1390000, 35)
            ));

        log.info("Seeded sample Phase 2 catalog products, images, and initial inventory.");
    }

    private void backfillMissingDemoImages() {
        List<ProductSummaryDto> existing = catalogAdminService
            .listProducts(null, null, null, null, PageRequest.of(0, 100))
            .items();
        int attached = 0;
        for (ProductSummaryDto summary : existing) {
            if (summary.primaryImageUrl() != null) {
                continue;
            }
            String imageUrl = DEMO_IMAGES_BY_SLUG.get(summary.slug());
            if (imageUrl != null) {
                catalogAdminService.addImageUrl(summary.id(), imageUrl, summary.name(), true, "127.0.0.1");
                attached++;
            }
        }
        if (attached > 0) {
            log.info("Attached demo product images to {} existing sample products.", attached);
        }
    }

    private void seedProduct(
        Long brandId,
        Long categoryId,
        String name,
        String shortDesc,
        String specsText,
        List<VariantSpec> variants
    ) {
        ProductDetailDto product = catalogAdminService.createProduct(
            new SaveProductRequest(brandId, categoryId, name, null, shortDesc, shortDesc, specsText, ProductStatus.PUBLISHED),
            "127.0.0.1"
        );
        String imageUrl = DEMO_IMAGES_BY_SLUG.get(product.slug());
        if (imageUrl != null) {
            catalogAdminService.addImageUrl(product.id(), imageUrl, product.name(), true, "127.0.0.1");
        }
        for (VariantSpec v : variants) {
            ProductVariantDto createdVariant = catalogAdminService.createVariant(
                product.id(),
                new CreateVariantRequest(
                    v.sku(),
                    v.name(),
                    v.attributesText(),
                    BigDecimal.valueOf(v.price()),
                    BigDecimal.valueOf(v.compareAtPrice())
                ),
                "127.0.0.1"
            );
            inventoryService.adjustStock(
                new AdjustStockRequest(null, createdVariant.id(), MovementType.INBOUND, v.initialStock(), "Nhập kho khởi tạo dữ liệu mẫu"),
                "127.0.0.1"
            );
        }
    }

    private record VariantSpec(
        String sku,
        String name,
        String attributesText,
        long price,
        long compareAtPrice,
        int initialStock
    ) {
    }
}
