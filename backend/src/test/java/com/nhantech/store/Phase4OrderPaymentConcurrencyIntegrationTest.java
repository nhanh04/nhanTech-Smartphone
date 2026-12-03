package com.nhantech.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhantech.store.inventory.InventoryService;
import com.nhantech.store.order.OrderPaidEvent;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
    "app.rate-limit.otp-max-requests=50",
    "app.vnpay.dev-simulator-enabled=true"
})
class Phase4OrderPaymentConcurrencyIntegrationTest {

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
    void checkoutCodRecalculatesPriceSnapshotsOwnershipAndCancel_TC04_TC06() throws Exception {
        Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

        long brandId = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of("name", "Anker P4"));
        long catId = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of("name", "Phụ kiện P4"));
        long prodId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandId,
            "categoryId", catId,
            "name", "Pin Dự Phòng P4",
            "status", "PUBLISHED"
        ));
        long variantId = createAndGetId(adminCookie, "/api/v1/admin/products/" + prodId + "/variants", Map.of(
            "sku", "P4-PWR-01",
            "name", "20000mAh Đen",
            "price", 1000000
        ));
        adjustInbound(adminCookie, variantId, 3);

        String c1Email = "p4c1@nhantech.vn";
        registerAndVerifyCustomer(c1Email, "CustPass123!", "Khách P4-1");
        Cookie c1Cookie = login(c1Email, "CustPass123!");

        String c2Email = "p4c2@nhantech.vn";
        registerAndVerifyCustomer(c2Email, "CustPass123!", "Khách P4-2");
        Cookie c2Cookie = login(c2Email, "CustPass123!");

        long addrId = createAndGetId(c1Cookie, "/api/v1/users/me/addresses", Map.of(
            "recipientName", "Khách P4-1",
            "phone", "0909000111",
            "province", "TP.HCM",
            "district", "Quận 1",
            "ward", "Bến Nghé",
            "streetLine", "10 Lê Lợi",
            "defaultAddress", true
        ));

        // Add to cart at 1,000,000 VND
        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(c1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", variantId, "quantity", 1))))
            .andExpect(status().isOk());

        // TC-06: Price changes on backend BEFORE checkout to 1,500,000 VND
        mockMvc.perform(put("/api/v1/admin/variants/" + variantId)
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "sku", "P4-PWR-01",
                    "name", "20000mAh Đen",
                    "price", 1500000
                ))))
            .andExpect(status().isOk());

        // Checkout with Idempotency-Key (BR-04 recalculates: 1,500,000 + 30,000 shipping = 1,530,000)
        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                .cookie(c1Cookie)
                .header("Idempotency-Key", "idem-p4-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "addressId", addrId,
                    "shippingMethod", "STANDARD",
                    "paymentMethod", "COD"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.subtotalAmount").value(1500000))
            .andExpect(jsonPath("$.data.shippingFee").value(30000))
            .andExpect(jsonPath("$.data.totalAmount").value(1530000))
            .andExpect(jsonPath("$.data.status").value("PENDING"))
            .andExpect(jsonPath("$.data.paymentStatus").value("UNPAID"))
            .andReturn();

        JsonNode orderJson = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("data");
        long orderId = orderJson.get("id").asLong();
        String orderCode = orderJson.get("orderCode").asText();

        // Duplicate request with same Idempotency-Key returns same order without double reservation
        mockMvc.perform(post("/api/v1/orders")
                .cookie(c1Cookie)
                .header("Idempotency-Key", "idem-p4-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "addressId", addrId,
                    "shippingMethod", "STANDARD",
                    "paymentMethod", "COD"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.orderCode").value(orderCode));

        assertThat(inventoryService.getAvailableQuantities(List.of(variantId)).get(variantId)).isEqualTo(2);

        // Mutating address and product price later does NOT affect Order snapshot (BR-05)
        mockMvc.perform(put("/api/v1/users/me/addresses/" + addrId)
                .cookie(c1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "recipientName", "Tên Mới",
                    "phone", "0909999999",
                    "province", "Hà Nội",
                    "district", "Hoàn Kiếm",
                    "ward", "Tràng Tiền",
                    "streetLine", "99 Hàng Bài",
                    "defaultAddress", true
                ))))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/orders/" + orderId).cookie(c1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.shippingAddress.streetLine").value("10 Lê Lợi"))
            .andExpect(jsonPath("$.data.items[0].unitPrice").value(1500000));

        // TC-04: Customer 2 cannot view or cancel Customer 1's order
        mockMvc.perform(get("/api/v1/orders/" + orderId).cookie(c2Cookie))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel").cookie(c2Cookie))
            .andExpect(status().isForbidden());

        // UC-12: Customer 1 cancels order -> inventory released
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                .cookie(c1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Đổi ý"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CANCELLED"))
            .andExpect(jsonPath("$.data.paymentStatus").value("CANCELLED"));

        assertThat(inventoryService.getAvailableQuantities(List.of(variantId)).get(variantId)).isEqualTo(3);
    }

    @Test
    void twoCustomersBuyLastItemConcurrently_TC07() throws Exception {
        Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

        long brandId = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of("name", "Race Brand"));
        long catId = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of("name", "Race Cat"));
        long prodId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandId,
            "categoryId", catId,
            "name", "Last Item Phone",
            "status", "PUBLISHED"
        ));
        long variantId = createAndGetId(adminCookie, "/api/v1/admin/products/" + prodId + "/variants", Map.of(
            "sku", "RACE-LAST-1",
            "name", "Bản duy nhất",
            "price", 5000000
        ));
        adjustInbound(adminCookie, variantId, 1);

        String u1 = "race1@nhantech.vn";
        String u2 = "race2@nhantech.vn";
        registerAndVerifyCustomer(u1, "CustPass123!", "Race 1");
        registerAndVerifyCustomer(u2, "CustPass123!", "Race 2");
        Cookie c1 = login(u1, "CustPass123!");
        Cookie c2 = login(u2, "CustPass123!");

        long addr1 = createAndGetId(c1, "/api/v1/users/me/addresses", Map.of(
            "recipientName", "Race 1", "phone", "0900000001",
            "province", "HCM", "district", "Q1", "ward", "P1", "streetLine", "1 A", "defaultAddress", true
        ));
        long addr2 = createAndGetId(c2, "/api/v1/users/me/addresses", Map.of(
            "recipientName", "Race 2", "phone", "0900000002",
            "province", "HCM", "district", "Q1", "ward", "P1", "streetLine", "2 B", "defaultAddress", true
        ));

        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(c1).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", variantId, "quantity", 1))))
            .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(c2).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", variantId, "quantity", 1))))
            .andExpect(status().isOk());

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Callable<Integer> task1 = () -> {
            ready.countDown();
            go.await();
            return mockMvc.perform(post("/api/v1/orders")
                    .cookie(c1)
                    .header("Idempotency-Key", "race-k1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "addressId", addr1, "shippingMethod", "STANDARD", "paymentMethod", "COD"
                    ))))
                .andReturn().getResponse().getStatus();
        };

        Callable<Integer> task2 = () -> {
            ready.countDown();
            go.await();
            return mockMvc.perform(post("/api/v1/orders")
                    .cookie(c2)
                    .header("Idempotency-Key", "race-k2")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "addressId", addr2, "shippingMethod", "STANDARD", "paymentMethod", "COD"
                    ))))
                .andReturn().getResponse().getStatus();
        };

        Future<Integer> f1 = pool.submit(task1);
        Future<Integer> f2 = pool.submit(task2);
        ready.await();
        go.countDown();

        int s1 = f1.get();
        int s2 = f2.get();
        pool.shutdown();

        assertThat(List.of(s1, s2)).containsExactlyInAnyOrder(201, 400);
        assertThat(inventoryService.getAvailableQuantities(List.of(variantId)).get(variantId)).isEqualTo(0);
    }

    @Test
    void vnpaySignatureVerificationAndIdempotentIpn_TC08_TC09() throws Exception {
        Cookie adminCookie = login("admin@nhantech.vn", "Admin@123456");

        long brandId = createAndGetId(adminCookie, "/api/v1/admin/brands", Map.of("name", "VNPay Brand"));
        long catId = createAndGetId(adminCookie, "/api/v1/admin/categories", Map.of("name", "VNPay Cat"));
        long prodId = createAndGetId(adminCookie, "/api/v1/admin/products", Map.of(
            "brandId", brandId, "categoryId", catId, "name", "iPad VNPay Test", "status", "PUBLISHED"
        ));
        long variantId = createAndGetId(adminCookie, "/api/v1/admin/products/" + prodId + "/variants", Map.of(
            "sku", "VNP-TEST-1", "name", "128GB", "price", 3000000
        ));
        adjustInbound(adminCookie, variantId, 5);

        String email = "vnpaycust@nhantech.vn";
        registerAndVerifyCustomer(email, "CustPass123!", "VNPay User");
        Cookie cCookie = login(email, "CustPass123!");

        long addrId = createAndGetId(cCookie, "/api/v1/users/me/addresses", Map.of(
            "recipientName", "VNPay User", "phone", "0908887777",
            "province", "HCM", "district", "Q3", "ward", "P7", "streetLine", "50 NTMK", "defaultAddress", true
        ));

        mockMvc.perform(post("/api/v1/cart/items")
                .cookie(cCookie).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("variantId", variantId, "quantity", 1))))
            .andExpect(status().isOk());

        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                .cookie(cCookie)
                .header("Idempotency-Key", "vnp-order-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "addressId", addrId, "shippingMethod", "STANDARD", "paymentMethod", "VNPAY"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.shippingFee").value(0))
            .andExpect(jsonPath("$.data.totalAmount").value(3000000))
            .andReturn();
        long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString())
            .get("data").get("id").asLong();

        MvcResult payRes = mockMvc.perform(post("/api/v1/payments/vnpay/create")
                .cookie(cCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("orderId", orderId))))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode payData = objectMapper.readTree(payRes.getResponse().getContentAsString()).get("data");
        String txnRef = payData.get("vnpTxnRef").asText();
        String paymentUrl = payData.get("paymentUrl").asText();
        assertThat(paymentUrl).contains("vnp_SecureHash=");

        // TC-09: Invalid signature rejected with RspCode 97, order stays PENDING
        mockMvc.perform(get("/api/v1/payments/vnpay/ipn")
                .param("vnp_TxnRef", txnRef)
                .param("vnp_Amount", "300000000")
                .param("vnp_ResponseCode", "00")
                .param("vnp_TransactionStatus", "00")
                .param("vnp_SecureHash", "deadbeefinvalid"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.RspCode").value("97"));

        mockMvc.perform(get("/api/v1/orders/" + orderId).cookie(cCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"));

        long paidEventsBefore = applicationEvents.stream(OrderPaidEvent.class)
            .filter(e -> e.orderId().equals(orderId)).count();
        assertThat(paidEventsBefore).isEqualTo(0);

        // Valid signed IPN marks order PAID
        mockMvc.perform(post("/api/v1/payments/vnpay/simulate-ipn")
                .cookie(cCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("vnpTxnRef", txnRef, "success", true))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.RspCode").value("00"));

        mockMvc.perform(get("/api/v1/orders/" + orderId).cookie(cCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
            .andExpect(jsonPath("$.data.status").value("PENDING"));

        // TC-08: Duplicate valid IPN is idempotent (RspCode 02, OrderPaidEvent still count 1)
        Map<String, String> signedParams = parseQueryParams(paymentUrl);
        signedParams.put("vnp_ResponseCode", "00");
        signedParams.put("vnp_TransactionStatus", "00");
        // Re-verify idempotency via simulate-ipn which calls processVnpayIpn with fresh valid hash
        mockMvc.perform(post("/api/v1/payments/vnpay/simulate-ipn")
                .cookie(cCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("vnpTxnRef", txnRef, "success", true))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.RspCode").value("02"));

        long paidEventsAfter = applicationEvents.stream(OrderPaidEvent.class)
            .filter(e -> e.orderId().equals(orderId)).count();
        assertThat(paidEventsAfter).isEqualTo(1);

        // Cancelling a PAID order marks paymentStatus = REFUND_REQUIRED and releases stock
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel").cookie(cCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CANCELLED"))
            .andExpect(jsonPath("$.data.paymentStatus").value("REFUND_REQUIRED"));

        assertThat(inventoryService.getAvailableQuantities(List.of(variantId)).get(variantId)).isEqualTo(5);
    }

    private Map<String, String> parseQueryParams(String url) {
        Map<String, String> map = new HashMap<>();
        String query = URI.create(url).getRawQuery();
        for (String pair : query.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                map.put(
                    URLDecoder.decode(pair.substring(0, idx), StandardCharsets.US_ASCII),
                    URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.US_ASCII)
                );
            }
        }
        return map;
    }

    private void adjustInbound(Cookie adminCookie, long variantId, int qty) throws Exception {
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                .cookie(adminCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "variantId", variantId,
                    "movementType", "INBOUND",
                    "quantity", qty,
                    "reason", "Khởi tạo tồn test Phase 4"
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
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asLong();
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

    private void registerAndVerifyCustomer(String email, String password, String fullName) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email, "password", password, "fullName", fullName, "phone", "0901234567"
                ))))
            .andExpect(status().isCreated());

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        Mockito.verify(javaMailSender, Mockito.atLeastOnce()).send(captor.capture());
        List<MimeMessage> msgs = new ArrayList<>(captor.getAllValues());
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
