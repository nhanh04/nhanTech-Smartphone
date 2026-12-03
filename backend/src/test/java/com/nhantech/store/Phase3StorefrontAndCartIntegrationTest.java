package com.nhantech.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "app.mail.enabled=true",
    "app.seed.catalog-enabled=false",
    "app.rate-limit.otp-max-requests=50"
})
class Phase3StorefrontAndCartIntegrationTest {

    private static final String SESSION_COOKIE = "NHANTECH_SESSION";
    private static final Pattern OTP_PATTERN = Pattern.compile(">\\s*(\\d{6})\\s*<");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @BeforeEach
    void setupMail() {
        Mockito.when(javaMailSender.createMimeMessage())
            .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        Mockito.doNothing().when(javaMailSender).send(Mockito.any(MimeMessage.class));
    }

    @Test
    void storefrontBrowseSearchFilterAndCartLifecycle_P3() throws Exception {
        Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

        long brandApple = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of("name", "Apple P3"));
        long brandAnker = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of("name", "Anker P3"));
        long catPhone = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of("name", "Điện thoại P3"));
        long catAcc = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of("name", "Phụ kiện P3"));

        // Product A: PUBLISHED, 2 variants (1 in stock, 1 out of stock)
        long phoneId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandApple,
            "categoryId", catPhone,
            "name", "iPhone P3 Pro",
            "shortDescription", "Flagship P3",
            "specsText", "{\"Chip\":\"A18 Pro\"}",
            "status", "PUBLISHED"
        ));
        long phoneVarInStock = createAndGetId(adminCookie, "/api/v1/admin/products/" + phoneId + "/variants", Map.of(
            "sku", "P3-IP-256",
            "name", "256GB Titan",
            "attributesText", "{\"Dung lượng\":\"256GB\",\"Màu\":\"Titan\"}",
            "price", 20000000
        ));
        long phoneVarOutOfStock = createAndGetId(adminCookie, "/api/v1/admin/products/" + phoneId + "/variants", Map.of(
            "sku", "P3-IP-512",
            "name", "512GB Đen",
            "price", 25000000
        ));
        adjustInbound(adminCookie, phoneVarInStock, 5);

        // Product B: PUBLISHED, accessory, in stock
        long chargerId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandAnker,
            "categoryId", catAcc,
            "name", "Sạc Anker 65W P3",
            "shortDescription", "Sạc nhanh GaN",
            "status", "PUBLISHED"
        ));
        long chargerVar = createAndGetId(adminCookie, "/api/v1/admin/products/" + chargerId + "/variants", Map.of(
            "sku", "P3-ANK-65W",
            "name", "65W Đen",
            "price", 900000
        ));
        adjustInbound(adminCookie, chargerVar, 10);

        // Product C: DRAFT (must NOT appear on storefront)
        long draftId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandApple,
            "categoryId", catPhone,
            "name", "Draft Phone P3",
            "status", "DRAFT"
        ));
        long draftVar = createAndGetId(adminCookie, "/api/v1/admin/products/" + draftId + "/variants", Map.of(
            "sku", "P3-DRAFT-1",
            "name", "Nháp",
            "price", 10000000
        ));
        adjustInbound(adminCookie, draftVar, 5);

        // Product D: DISCONTINUED (must NOT appear on storefront or be addable to cart)
        long discId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandApple,
            "categoryId", catPhone,
            "name", "Discontinued Phone P3",
            "status", "DISCONTINUED"
        ));
        long discVar = createAndGetId(adminCookie, "/api/v1/admin/products/" + discId + "/variants", Map.of(
            "sku", "P3-DISC-1",
            "name", "Ngừng bán",
            "price", 5000000
        ));

        // 1. Public list hides DRAFT and DISCONTINUED
        mockMvc.perform(get("/api/v1/products?sort=price_asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalElements").value(2))
            .andExpect(jsonPath("$.data.items[0].id").value(chargerId))
            .andExpect(jsonPath("$.data.items[1].id").value(phoneId));

        // Filter by attribute & price range & inStock
        mockMvc.perform(get("/api/v1/products?attr=256GB&minPrice=15000000&inStock=true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalElements").value(1))
            .andExpect(jsonPath("$.data.items[0].id").value(phoneId));

        // Keyword search
        mockMvc.perform(get("/api/v1/products?keyword=GaN"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalElements").value(1))
            .andExpect(jsonPath("$.data.items[0].id").value(chargerId));

        // DRAFT / DISCONTINUED product detail returns 404
        mockMvc.perform(get("/api/v1/products/" + draftId)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/products/" + discId)).andExpect(status().isNotFound());

        // Published product detail includes stock quantities
        mockMvc.perform(get("/api/v1/products/" + phoneId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalAvailableStock").value(5))
            .andExpect(jsonPath("$.data.variants.length()").value(2));

        // 2. Cart tests (UC-07, P3-09)
        mockMvc.perform(get("/api/v1/cart")).andExpect(status().isUnauthorized());

        String cust1Email = "p3cust1@nhantech.vn";
        registerAndVerifyCustomer(cust1Email, "CustPass123!", "Khách 1");
        Cookie cust1Cookie = login(cust1Email, "CustPass123!");

        String cust2Email = "p3cust2@nhantech.vn";
        registerAndVerifyCustomer(cust2Email, "CustPass123!", "Khách 2");
        Cookie cust2Cookie = login(cust2Email, "CustPass123!");

        // Cannot add DISCONTINUED or DRAFT product to cart
        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", discVar, "quantity", 1))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("PRODUCT_NOT_AVAILABLE"));

        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", draftVar, "quantity", 1))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("PRODUCT_NOT_AVAILABLE"));

        // Cannot add out-of-stock or over-stock quantity
        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", phoneVarOutOfStock, "quantity", 1))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", phoneVarInStock, "quantity", 6))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        // Valid add & merge quantity
        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", chargerVar, "quantity", 2))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalQuantity").value(2))
            .andExpect(jsonPath("$.data.estimatedSubtotal").value(1800000))
            .andExpect(jsonPath("$.data.pricingNote").isNotEmpty());

        MvcResult cartRes = mockMvc.perform(get("/api/v1/cart").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andReturn();
        long cartItemId = objectMapper.readTree(cartRes.getResponse().getContentAsString())
            .get("data").get("items").get(0).get("id").asLong();

        // BR-08: Customer 2 cannot modify Customer 1's cart item
        mockMvc.perform(put("/api/v1/cart/items/" + cartItemId)
                .cookie(cust2Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("quantity", 1))))
            .andExpect(status().isForbidden());

        // Customer 1 updates quantity
        mockMvc.perform(put("/api/v1/cart/items/" + cartItemId)
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("quantity", 3))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.estimatedSubtotal").value(2700000));

        // If Admin discontinues variant, cart flags item as unavailable
        mockMvc.perform(patch("/api/v1/admin/variants/" + chargerVar + "/discontinue")
                .cookie(adminCookie))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/cart").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.hasUnavailableItems").value(true))
            .andExpect(jsonPath("$.data.items[0].purchasable").value(false));

        // Remove item
        mockMvc.perform(delete("/api/v1/cart/items/" + cartItemId).cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalQuantity").value(0));
    }

    @Test
    void profileAndAddressOwnershipLifecycle_UC08() throws Exception {
        String cust1Email = "addr1@nhantech.vn";
        registerAndVerifyCustomer(cust1Email, "CustPass123!", "Người Dùng Địa Chỉ");
        Cookie cust1Cookie = login(cust1Email, "CustPass123!");

        String cust2Email = "addr2@nhantech.vn";
        registerAndVerifyCustomer(cust2Email, "CustPass123!", "Người Dùng Khác");
        Cookie cust2Cookie = login(cust2Email, "CustPass123!");

        // First address becomes default automatically
        long addr1Id = createAndGetId(cust1Cookie, "/api/v1/users/me/addresses", Map.of(
            "recipientName", "Nguyễn Văn A",
            "phone", "0901112222",
            "province", "TP. Hồ Chí Minh",
            "district", "Quận 1",
            "ward", "Phường Bến Nghé",
            "streetLine", "12 Nguyễn Huệ",
            "defaultAddress", false
        ));

        // Second address set as default replaces first (using GPS location without district)
        long addr2Id = createAndGetId(cust1Cookie, "/api/v1/users/me/addresses", Map.ofEntries(
            Map.entry("recipientName", "Nguyễn Văn A"),
            Map.entry("phone", "0903334444"),
            Map.entry("province", "Hà Nội"),
            Map.entry("district", ""),
            Map.entry("ward", "Dịch Vọng"),
            Map.entry("streetLine", "88 Xuân Thủy"),
            Map.entry("latitude", 21.0369),
            Map.entry("longitude", 105.7824),
            Map.entry("locationSource", "GPS"),
            Map.entry("defaultAddress", true)
        ));

        mockMvc.perform(get("/api/v1/users/me/addresses").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(addr2Id))
            .andExpect(jsonPath("$.data[0].defaultAddress").value(true))
            .andExpect(jsonPath("$.data[0].locationSource").value("GPS"))
            .andExpect(jsonPath("$.data[0].latitude").value(21.0369))
            .andExpect(jsonPath("$.data[0].longitude").value(105.7824))
            .andExpect(jsonPath("$.data[1].defaultAddress").value(false))
            .andExpect(jsonPath("$.data[1].locationSource").value("MANUAL"));

        // BR-08: Customer 2 cannot edit or delete Customer 1's address
        mockMvc.perform(delete("/api/v1/users/me/addresses/" + addr1Id).cookie(cust2Cookie))
            .andExpect(status().isForbidden());

        // Deleting default promotes remaining address
        mockMvc.perform(delete("/api/v1/users/me/addresses/" + addr2Id).cookie(cust1Cookie))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me/addresses").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].id").value(addr1Id))
            .andExpect(jsonPath("$.data[0].defaultAddress").value(true));
    }

    private void adjustInbound(Cookie adminCookie, long variantId, int qty) throws Exception {
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "variantId", variantId,
                    "movementType", "INBOUND",
                    "quantity", qty,
                    "reason", "Khởi tạo tồn test Phase 3"
                ))))
            .andExpect(status().isOk());
    }

    private long createAndGetId(Cookie cookie, String uri, Map<String, Object> body) throws Exception {
        MvcResult res = mockMvc.perform(post(uri)
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("data").get("id").asLong();
    }

    private Cookie login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isOk())
            .andReturn();
        Cookie cookie = res.getResponse().getCookie(SESSION_COOKIE);
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private void registerAndVerifyCustomer(String email, String password, String fullName) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password,
                    "fullName", fullName,
                    "phone", "0901234567"
                ))))
            .andExpect(status().isCreated());

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        Mockito.verify(javaMailSender, Mockito.atLeastOnce()).send(captor.capture());
        List<MimeMessage> msgs = captor.getAllValues();
        String otp = null;
        for (int i = msgs.size() - 1; i >= 0; i--) {
            MimeMessage msg = msgs.get(i);
            if (msg.getAllRecipients() != null
                && email.equalsIgnoreCase(msg.getAllRecipients()[0].toString())) {
                Matcher matcher = OTP_PATTERN.matcher(String.valueOf(msg.getContent()));
                if (matcher.find()) {
                    otp = matcher.group(1);
                    break;
                }
            }
        }
        assertThat(otp).isNotNull();

        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "otp", otp))))
            .andExpect(status().isOk());
    }
}
