package com.nhantech.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhantech.store.inventory.InventoryDtos.InventoryItemDto;
import com.nhantech.store.inventory.InventoryService;
import com.nhantech.store.inventory.MovementType;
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
import org.springframework.data.domain.PageRequest;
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
class Phase5OperationsAndSecurityIntegrationTest {

        private static final String SESSION_COOKIE = "NHANTECH_SESSION";
        private static final Pattern OTP_PATTERN = Pattern.compile(">\\s*(\\d{6})\\s*<");

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private InventoryService inventoryService;

        @MockitoBean
        private JavaMailSender javaMailSender;

        @BeforeEach
        void setupMail() {
                Mockito.when(javaMailSender.createMimeMessage())
                                .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
                Mockito.doNothing().when(javaMailSender).send(Mockito.any(MimeMessage.class));
        }

        @Test
        void adminOrderLifecycleStockCommitAndReturnRestock_UC16_BR10() throws Exception {
                Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

                long brandId = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of("name", "Apple P5"));
                long catId = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of("name", "Phụ kiện P5"));
                long prodId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
                                "brandId", brandId,
                                "categoryId", catId,
                                "name", "Tai nghe P5",
                                "status", "PUBLISHED"));
                long variantId = createAndGetId(adminCookie, "/api/v1/admin/products/" + prodId + "/variants", Map.of(
                                "sku", "P5-AUD-01",
                                "name", "Trắng",
                                "price", 1500000));
                adjustInbound(adminCookie, variantId, 5);

                String custEmail = "p5cust@nhantech.vn";
                registerAndVerifyCustomer(custEmail, "CustPass123!", "Khách Phase 5");
                Cookie custCookie = login(custEmail, "CustPass123!");

                long addrId = createAndGetId(custCookie, "/api/v1/users/me/addresses", Map.of(
                                "recipientName", "Khách Phase 5",
                                "phone", "0909555666",
                                "province", "TP. Hồ Chí Minh",
                                "district", "",
                                "ward", "Phường Bến Nghé",
                                "streetLine", "100 Nguyễn Huệ",
                                "defaultAddress", true));

                // Create COD order for qty=2
                addCartItem(custCookie, variantId, 2);
                JsonNode codOrder = createOrder(custCookie, addrId, "COD", "p5-cod-1");
                long codOrderId = codOrder.get("id").asLong();
                String codOrderCode = codOrder.get("orderCode").asText();

                // Create VNPay order for qty=1 (remains unpaid PENDING)
                addCartItem(custCookie, variantId, 1);
                JsonNode vnpayOrder = createOrder(custCookie, addrId, "VNPAY", "p5-vnpay-1");
                long vnpayOrderId = vnpayOrder.get("id").asLong();

                InventoryItemDto afterCheckout = inventoryService.getByVariantId(variantId);
                assertThat(afterCheckout.onHandQuantity()).isEqualTo(5);
                assertThat(afterCheckout.reservedQuantity()).isEqualTo(3);
                assertThat(afterCheckout.availableQuantity()).isEqualTo(2);

                // Cannot confirm unpaid VNPay order
                mockMvc.perform(patch("/api/v1/admin/orders/" + vnpayOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("targetStatus", "CONFIRMED"))))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code").value("PAYMENT_INVALID_STATE"));

                // Invalid transition PENDING -> SHIPPED rejected
                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "targetStatus", "SHIPPED",
                                                "trackingCode", "GHN-ERR"))))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code").value("ORDER_INVALID_TRANSITION"));

                // Valid lifecycle: PENDING -> CONFIRMED -> PROCESSING -> SHIPPED -> DELIVERED
                // -> COMPLETED
                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "targetStatus", "CONFIRMED",
                                                "note", "Đã gọi xác nhận khách"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("targetStatus", "PROCESSING"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("PROCESSING"));

                // Missing trackingCode on PROCESSING -> SHIPPED must fail
                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("targetStatus", "SHIPPED"))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

                // Ship with trackingCode commits reserved stock (deducts real onHand &
                // reserved)
                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "targetStatus", "SHIPPED",
                                                "trackingCode", "GHN-2026-888",
                                                "carrierName", "Giao hàng nhanh"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("SHIPPED"))
                                .andExpect(jsonPath("$.data.trackingCode").value("GHN-2026-888"))
                                .andExpect(jsonPath("$.data.carrierName").value("Giao hàng nhanh"));

                InventoryItemDto afterShipped = inventoryService.getByVariantId(variantId);
                assertThat(afterShipped.onHandQuantity()).isEqualTo(3);
                assertThat(afterShipped.reservedQuantity()).isEqualTo(1);
                assertThat(afterShipped.availableQuantity()).isEqualTo(2);

                boolean hasDeductMovement = inventoryService.listMovements(variantId, PageRequest.of(0, 20))
                                .items().stream()
                                .anyMatch(m -> m.movementType() == MovementType.DEDUCT_RESERVED
                                                && m.quantityDelta() == -2);
                assertThat(hasDeductMovement).isTrue();

                // Delivered marks COD as PAID
                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("targetStatus", "DELIVERED"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("DELIVERED"))
                                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));

                mockMvc.perform(patch("/api/v1/admin/orders/" + codOrderId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("targetStatus", "COMPLETED"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

                // Filter queue in Admin
                mockMvc.perform(get("/api/v1/admin/orders")
                                .cookie(adminCookie)
                                .param("status", "COMPLETED")
                                .param("keyword", codOrderCode))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.items.length()").value(1))
                                .andExpect(jsonPath("$.data.items[0].trackingCode").value("GHN-2026-888"));

                // Customer order list & detail expose trackingCode & carrierName
                mockMvc.perform(get("/api/v1/orders").cookie(custCookie))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath(
                                                "$.data.items[?(@.orderCode == '" + codOrderCode + "')].trackingCode")
                                                .value("GHN-2026-888"));
                mockMvc.perform(get("/api/v1/orders/" + codOrderId).cookie(custCookie))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.trackingCode").value("GHN-2026-888"))
                                .andExpect(jsonPath("$.data.carrierName").value("Giao hàng nhanh"));

                // Create second COD order to test DELIVERY_FAILED -> RETURNED restocking
                addCartItem(custCookie, variantId, 1);
                long failOrderId = createOrder(custCookie, addrId, "COD", "p5-cod-fail").get("id").asLong();
                mockMvc.perform(patch("/api/v1/admin/orders/" + failOrderId + "/status").cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\":\"CONFIRMED\"}"))
                                .andExpect(status().isOk());
                mockMvc.perform(patch("/api/v1/admin/orders/" + failOrderId + "/status").cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\":\"PROCESSING\"}"))
                                .andExpect(status().isOk());
                mockMvc.perform(patch("/api/v1/admin/orders/" + failOrderId + "/status").cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetStatus\":\"SHIPPED\",\"trackingCode\":\"GHN-FAIL-1\"}"))
                                .andExpect(status().isOk());
                mockMvc.perform(patch("/api/v1/admin/orders/" + failOrderId + "/status").cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetStatus\":\"DELIVERY_FAILED\",\"note\":\"Khách không nghe máy\"}"))
                                .andExpect(status().isOk());
                mockMvc.perform(patch("/api/v1/admin/orders/" + failOrderId + "/status").cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\":\"RETURNED\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("RETURNED"));

                InventoryItemDto afterReturn = inventoryService.getByVariantId(variantId);
                assertThat(afterReturn.onHandQuantity()).isEqualTo(3);
        }

        @Test
        void staffRbacPermissionsLockSessionRevocationAndSecurityHeaders_UC18_UC19_TC03_TC12() throws Exception {
                Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

                // TC-03: Guest rejected + security headers verified
                mockMvc.perform(get("/api/v1/admin/orders"))
                                .andExpect(status().isUnauthorized())
                                .andExpect(header().string("X-Frame-Options", "DENY"))
                                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));

                // Customer rejected on Admin Orders
                registerAndVerifyCustomer("p5guestchk@nhantech.vn", "CustPass123!", "Khách thường");
                Cookie custCookie = login("p5guestchk@nhantech.vn", "CustPass123!");
                mockMvc.perform(get("/api/v1/admin/orders").cookie(custCookie))
                                .andExpect(status().isForbidden());

                // UC-19: Admin creates Staff user directly (ACTIVE & verified)
                MvcResult createStaffRes = mockMvc.perform(post("/api/v1/admin/users")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "email", "staff.p5@nhantech.vn",
                                                "password", "StaffPass123!",
                                                "fullName", "Nhân viên Vận hành",
                                                "phone", "0901234567",
                                                "roles", List.of("STAFF")))))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                                .andReturn();

                long staffId = objectMapper.readTree(createStaffRes.getResponse().getContentAsString())
                                .path("data").path("id").asLong();

                Cookie staffCookie = login("staff.p5@nhantech.vn", "StaffPass123!");

                // Staff CAN read orders (has ORDER_READ)
                mockMvc.perform(get("/api/v1/admin/orders").cookie(staffCookie))
                                .andExpect(status().isOk());

                // Staff CANNOT view or manage inventory
                mockMvc.perform(get("/api/v1/admin/inventory").cookie(staffCookie))
                                .andExpect(status().isForbidden());
                mockMvc.perform(get("/api/v1/admin/warehouses").cookie(staffCookie))
                                .andExpect(status().isForbidden());
                mockMvc.perform(get("/api/v1/admin/inventory/movements").cookie(staffCookie))
                                .andExpect(status().isForbidden());
                mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                                .cookie(staffCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"variantId\":1,\"movementType\":\"INBOUND\",\"quantity\":1,\"reason\":\"Test\"}"))
                                .andExpect(status().isForbidden());

                // TC-12: Staff CANNOT lock users (lacks USER_WRITE) -> 403 + Audit log
                // ACCESS_DENIED
                mockMvc.perform(patch("/api/v1/admin/users/" + staffId + "/status")
                                .cookie(staffCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"LOCKED\",\"reason\":\"Test\"}"))
                                .andExpect(status().isForbidden());

                mockMvc.perform(get("/api/v1/admin/audit-logs")
                                .cookie(adminCookie)
                                .param("action", "ACCESS_DENIED"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.items[?(@.actorEmail == 'staff.p5@nhantech.vn')]")
                                                .isNotEmpty());

                // Staff CAN access catalog & orders, CANNOT view/manage users, audit logs or inventory
                mockMvc.perform(get("/api/v1/admin/products").cookie(staffCookie))
                                .andExpect(status().isOk());
                mockMvc.perform(get("/api/v1/admin/users").cookie(staffCookie))
                                .andExpect(status().isForbidden());
                mockMvc.perform(get("/api/v1/admin/audit-logs").cookie(staffCookie))
                                .andExpect(status().isForbidden());

                // Admin does not use customer cart/order/payment endpoints
                mockMvc.perform(get("/api/v1/cart").cookie(adminCookie))
                                .andExpect(status().isForbidden());
                mockMvc.perform(get("/api/v1/orders").cookie(adminCookie))
                                .andExpect(status().isForbidden());

                // Phone is required on registration
                mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "email", "nophone@nhantech.vn",
                                                "password", "CustPass123!",
                                                "fullName", "No Phone"))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

                // Creating or updating an account with 2 roles simultaneously is rejected
                mockMvc.perform(post("/api/v1/admin/users")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "email", "dualrole.p5@nhantech.vn",
                                                "password", "DualPass123!",
                                                "fullName", "Tài khoản 2 vai trò",
                                                "phone", "0901234568",
                                                "roles", List.of("CUSTOMER", "STAFF")))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

                mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/roles")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "roles", List.of("ADMIN", "STAFF")))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

                // UC-18: Locking Staff immediately revokes active session and blocks new login
                mockMvc.perform(patch("/api/v1/admin/users/" + staffId + "/status")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "status", "LOCKED",
                                                "reason", "Nghỉ việc bàn giao"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("LOCKED"))
                                .andExpect(jsonPath("$.data.lockReason").value("Nghỉ việc bàn giao"));

                mockMvc.perform(get("/api/v1/auth/me").cookie(staffCookie))
                                .andExpect(status().isUnauthorized());

                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "email", "staff.p5@nhantech.vn",
                                                "password", "StaffPass123!"))))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
        }

        private void addCartItem(Cookie cookie, long variantId, int qty) throws Exception {
                mockMvc.perform(post("/api/v1/cart/items")
                                .cookie(cookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper
                                                .writeValueAsString(Map.of("variantId", variantId, "quantity", qty))))
                                .andExpect(status().isOk());
        }

        private JsonNode createOrder(Cookie cookie, long addressId, String paymentMethod, String idemKey)
                        throws Exception {
                MvcResult res = mockMvc.perform(post("/api/v1/orders")
                                .cookie(cookie)
                                .header("Idempotency-Key", idemKey)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "addressId", addressId,
                                                "shippingMethod", "STANDARD",
                                                "paymentMethod", paymentMethod))))
                                .andExpect(status().isCreated())
                                .andReturn();
                return objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
        }

        private void adjustInbound(Cookie adminCookie, long variantId, int qty) throws Exception {
                mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                                .cookie(adminCookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "variantId", variantId,
                                                "movementType", "INBOUND",
                                                "quantity", qty,
                                                "reason", "Khởi tạo tồn kho test Phase 5"))))
                                .andExpect(status().isOk());
        }

        private long createAndGetId(Cookie cookie, String uri, Map<String, Object> body) throws Exception {
                MvcResult res = mockMvc.perform(post(uri)
                                .cookie(cookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(body)))
                                .andExpect(status().isCreated())
                                .andReturn();
                return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("id").asLong();
        }

        private void registerAndVerifyCustomer(String email, String password, String fullName) throws Exception {
                mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                                "email", email,
                                                "password", password,
                                                "fullName", fullName,
                                                "phone", "0909888999"))))
                                .andExpect(status().isCreated());

                ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
                Mockito.verify(javaMailSender, Mockito.atLeastOnce()).send(captor.capture());
                List<MimeMessage> messages = captor.getAllValues();
                MimeMessage latest = messages.get(messages.size() - 1);
                String html = (String) latest.getContent();
                Matcher matcher = OTP_PATTERN.matcher(html);
                assertThat(matcher.find()).isTrue();
                String otp = matcher.group(1);

                mockMvc.perform(post("/api/v1/auth/verify-email")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("email", email, "otp", otp))))
                                .andExpect(status().isOk());
        }

        private Cookie login(String email, String password) throws Exception {
                MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                                .andExpect(status().isOk())
                                .andReturn();
                Cookie cookie = res.getResponse().getCookie(SESSION_COOKIE);
                assertThat(cookie).isNotNull();
                return cookie;
        }
}
