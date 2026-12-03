package com.nhantech.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhantech.store.inventory.InventoryAdjustedEvent;
import com.nhantech.store.inventory.InventoryService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@RecordApplicationEvents
@TestPropertySource(properties = {
    "app.mail.enabled=true",
    "app.seed.catalog-enabled=false",
    "app.rate-limit.otp-max-requests=50"
})
class Phase2CatalogAndInventoryIntegrationTest {

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void registerUploadDir(DynamicPropertyRegistry registry) {
        registry.add("app.upload.dir", () -> tempUploadDir.toAbsolutePath().toString());
    }

    private static final String SESSION_COOKIE = "NHANTECH_SESSION";
    private static final Pattern OTP_PATTERN = Pattern.compile(">\\s*(\\d{6})\\s*<");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ApplicationEvents applicationEvents;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @BeforeEach
    void setupMail() {
        Mockito.when(javaMailSender.createMimeMessage())
            .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        Mockito.doNothing().when(javaMailSender).send(Mockito.any(MimeMessage.class));
    }

    @Test
    void catalogCrudDuplicateSkuDiscontinueImageUploadAndInventoryRules_P2() throws Exception {
        Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

        // 1. Create Brand + duplicate check
        long brandId = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of(
            "name", "Apple Test",
            "description", "Thương hiệu test"
        ));
        mockMvc.perform(post("/api/v1/admin/brands")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "apple test"))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("DUPLICATE_RESOURCE"));

        // 2. Create Category + duplicate check
        long categoryId = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of(
            "name", "Điện thoại Test",
            "description", "Danh mục test"
        ));
        mockMvc.perform(post("/api/v1/admin/categories")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Điện thoại Test"))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("DUPLICATE_RESOURCE"));

        // 3. Create Product & Publish
        long productId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandId,
            "categoryId", categoryId,
            "name", "iPhone 16 Pro Test",
            "shortDescription", "Flagship test",
            "status", "DRAFT"
        ));

        mockMvc.perform(patch("/api/v1/admin/products/" + productId + "/status")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "PUBLISHED"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        // 4. Create Variant + check BR-02 duplicate SKU
        long variantId = createAndGetId(adminCookie, "/api/v1/admin/products/" + productId + "/variants", Map.of(
            "sku", "IP16P-TEST-256",
            "name", "256GB Titan",
            "price", 29990000
        ));

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/variants")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "sku", "ip16p-test-256",
                    "name", "Duplicate SKU",
                    "price", 29990000
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("SKU_ALREADY_EXISTS"));

        // 5. Upload valid PNG image and reject invalid file type
        MockMultipartFile pngFile = new MockMultipartFile(
            "file", "phone.png", "image/png", new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10}
        );
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/admin/products/" + productId + "/images/upload")
                .file(pngFile)
                .param("primary", "true")
                .cookie(adminCookie))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.primary").value(true))
            .andReturn();
        String imageUrl = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
            .get("data").get("imageUrl").asText();
        assertThat(imageUrl).startsWith("/uploads/products/");

        mockMvc.perform(get(imageUrl))
            .andExpect(status().isOk());

        MockMultipartFile badFile = new MockMultipartFile(
            "file", "virus.txt", "text/plain", "not-an-image".getBytes()
        );
        mockMvc.perform(multipart("/api/v1/admin/products/" + productId + "/images/upload")
                .file(badFile)
                .cookie(adminCookie))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_FILE_UPLOAD"));

        // 6. Inventory: initial 0, INBOUND +15, OUTBOUND -5, reject negative -11 (BR-10)
        mockMvc.perform(get("/api/v1/admin/inventory/variants/" + variantId)
                .cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.onHandQuantity").value(0))
            .andExpect(jsonPath("$.data.availableQuantity").value(0));

        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "variantId", variantId,
                    "movementType", "INBOUND",
                    "quantity", 15,
                    "reason", "Nhập hàng lô đầu"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.onHandQuantity").value(15))
            .andExpect(jsonPath("$.data.availableQuantity").value(15));

        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "variantId", variantId,
                    "movementType", "OUTBOUND",
                    "quantity", 5,
                    "reason", "Xuất trưng bày"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.onHandQuantity").value(10))
            .andExpect(jsonPath("$.data.availableQuantity").value(10));

        // Negative stock must be rejected
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "variantId", variantId,
                    "movementType", "OUTBOUND",
                    "quantity", 11,
                    "reason", "Xuất quá tồn"
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("NEGATIVE_STOCK_NOT_ALLOWED"));

        // Missing reason must be rejected
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "variantId", variantId,
                    "movementType", "INBOUND",
                    "quantity", 2,
                    "reason", ""
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // Check public InventoryService availableQuantity and movement history
        assertThat(inventoryService.getAvailableQuantities(List.of(variantId)).get(variantId)).isEqualTo(10);
        mockMvc.perform(get("/api/v1/admin/inventory/movements?variantId=" + variantId)
                .cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items.length()").value(2));

        // Verify InventoryAdjustedEvent emitted (P2-09)
        long eventsCount = applicationEvents.stream(InventoryAdjustedEvent.class)
            .filter(e -> e.variantId().equals(variantId))
            .count();
        assertThat(eventsCount).isEqualTo(2);

        // 7. Discontinue variant instead of deleting (P2-04)
        mockMvc.perform(patch("/api/v1/admin/variants/" + variantId + "/discontinue")
                .cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("DISCONTINUED"));

        // Audit log contains inventory and catalog events
        mockMvc.perform(get("/api/v1/admin/audit-logs?action=INVENTORY_ADJUSTED")
                .cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void rbacChecksForCatalogAndInventory_TC12() throws Exception {
        Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

        // Customer cannot access catalog or inventory admin endpoints
        String custEmail = "p2cust@nhantech.vn";
        registerAndVerifyCustomer(custEmail, "CustPass123!", "Khách Phase 2");
        Cookie custCookie = login(custEmail, "CustPass123!");

        mockMvc.perform(post("/api/v1/admin/brands")
                .cookie(custCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Forbidden Brand"))))
            .andExpect(status().isForbidden());

        // Staff has CATALOG_WRITE & INVENTORY_WRITE, but NOT ROLE_WRITE
        String staffEmail = "p2staff@nhantech.vn";
        long staffId = registerAndVerifyCustomer(staffEmail, "StaffPass123!", "Nhân Viên Phase 2");
        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/roles")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("roles", List.of("STAFF")))))
            .andExpect(status().isOk());

        Cookie staffCookie = login(staffEmail, "StaffPass123!");
        mockMvc.perform(post("/api/v1/admin/brands")
                .cookie(staffCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Staff Created Brand"))))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/roles")
                .cookie(staffCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("roles", List.of("ADMIN")))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));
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

    private long registerAndVerifyCustomer(String email, String password, String fullName) throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password,
                    "fullName", fullName,
                    "phone", "0901234567"
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long userId = objectMapper.readTree(regRes.getResponse().getContentAsString())
            .get("data").get("userId").asLong();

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
        return userId;
    }
}
