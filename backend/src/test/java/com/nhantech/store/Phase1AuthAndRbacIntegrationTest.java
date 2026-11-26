package com.nhantech.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
    "app.rate-limit.login-max-attempts=5",
    "app.rate-limit.otp-max-requests=50"
})
class Phase1AuthAndRbacIntegrationTest {

    private static final Pattern OTP_PATTERN = Pattern.compile(">\\s*(\\d{6})\\s*<");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @BeforeEach
    void setupMailMock() {
        when(javaMailSender.createMimeMessage())
            .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        doNothing().when(javaMailSender).send(any(MimeMessage.class));
    }

    @Test
    void registerVerifyEmailDuplicateAndLoginLogoutFlow_TC01_TC02() throws Exception {
        String email = "khach1@nhantech.vn";
        String password = "Password123!";

        // 1. Register customer
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password,
                    "fullName", "Nguyễn Văn Khách",
                    "phone", "0901234567"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"));

        // TC-01: Duplicate email must be rejected
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password,
                    "fullName", "Duplicate User"
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));

        // Login before verification must fail
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_VERIFIED"));

        // Wrong OTP rejected
        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "otp", "000000"
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_OTP"));

        // Correct OTP activates account
        String otp = extractLatestOtpForRecipient(email);
        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "otp", otp
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        // TC-02: Wrong password rejected
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "WrongPassword!"
                ))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        // Valid login issues tokens
        JsonNode loginData = loginAndGetData(email, password);
        String accessToken = loginData.get("accessToken").asText();
        String refreshToken = loginData.get("refreshToken").asText();
        assertThat(accessToken).isNotBlank();
        assertThat(refreshToken).isNotBlank();

        // Access /me works
        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value(email));

        // Refresh rotates token
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
            .andExpect(status().isOk())
            .andReturn();
        String rotatedRefresh = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
            .get("data").get("refreshToken").asText();

        // Logout revokes refresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", rotatedRefresh))))
            .andExpect(status().isOk());

        // Using revoked refresh token fails
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", rotatedRefresh))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void forgotAndResetPasswordSingleUseOtp_UC03() throws Exception {
        String email = "resetuser@nhantech.vn";
        String oldPass = "OldPass123!";
        String newPass = "NewPass456!";
        registerAndVerifyCustomer(email, oldPass, "Người Dùng Reset");

        JsonNode initialLogin = loginAndGetData(email, oldPass);
        String oldRefresh = initialLogin.get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email))))
            .andExpect(status().isOk());

        String resetOtp = extractLatestOtpForRecipient(email);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "otp", resetOtp,
                    "newPassword", newPass
                ))))
            .andExpect(status().isOk());

        // Reusing same OTP must fail
        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "otp", resetOtp,
                    "newPassword", "AnotherPass789!"
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_OTP"));

        // Old refresh token was revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefresh))))
            .andExpect(status().isUnauthorized());

        // New password works
        loginAndGetData(email, newPass);
    }

    @Test
    void rbacGuestCustomerStaffAndLastAdminProtection_TC03_TC12() throws Exception {
        // TC-03: Guest calling admin API rejected
        mockMvc.perform(get("/api/v1/admin/users"))
            .andExpect(status().isUnauthorized());

        // Customer calling admin API rejected
        String customerEmail = "cust_rbac@nhantech.vn";
        registerAndVerifyCustomer(customerEmail, "Customer123!", "Khách RBAC");
        String customerToken = loginAndGetData(customerEmail, "Customer123!").get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/users")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // Seeded Admin logs in
        JsonNode adminLogin = loginAndGetData("admin@nhantech.vn", "Admin@123456");
        String adminToken = adminLogin.get("accessToken").asText();
        long adminId = adminLogin.get("user").get("id").asLong();

        // Last Admin cannot be locked or demoted (P1-07)
        mockMvc.perform(patch("/api/v1/admin/users/" + adminId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "status", "LOCKED",
                    "reason", "Test khóa admin cuối"
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("LAST_ADMIN_PROTECTED"));

        mockMvc.perform(put("/api/v1/admin/users/" + adminId + "/roles")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "roles", List.of("STAFF")
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("LAST_ADMIN_PROTECTED"));

        // Create a STAFF account via Admin role assignment
        String staffEmail = "staff_rbac@nhantech.vn";
        long staffId = registerAndVerifyCustomer(staffEmail, "StaffPass123!", "Nhân Viên Test");

        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/roles")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "roles", List.of("STAFF")
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.roles[0]").value("STAFF"));

        String staffToken = loginAndGetData(staffEmail, "StaffPass123!").get("accessToken").asText();

        // TC-12: Staff lacks ROLE_WRITE and AUDIT_READ -> forbidden and logged
        mockMvc.perform(get("/api/v1/admin/audit-logs")
                .header("Authorization", "Bearer " + staffToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // Admin can see ACCESS_DENIED audit log
        mockMvc.perform(get("/api/v1/admin/audit-logs?action=ACCESS_DENIED")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void bruteForceLoginProtection_P1_08() throws Exception {
        String email = "bruteforce@nhantech.vn";
        registerAndVerifyCustomer(email, "CorrectPass123!", "Brute Force Test");

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "email", email,
                        "password", "WrongPass!"
                    ))))
                .andExpect(status().isUnauthorized());
        }

        // 6th attempt must be rate-limited (429)
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "CorrectPass123!"
                ))))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }

    private long registerAndVerifyCustomer(String email, String password, String fullName) throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password,
                    "fullName", fullName
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long userId = objectMapper.readTree(regRes.getResponse().getContentAsString())
            .get("data").get("userId").asLong();

        String otp = extractLatestOtpForRecipient(email);
        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "otp", otp
                ))))
            .andExpect(status().isOk());
        return userId;
    }

    private JsonNode loginAndGetData(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }

    private String extractLatestOtpForRecipient(String recipientEmail) throws Exception {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender, atLeastOnce()).send(captor.capture());

        List<MimeMessage> sentMessages = captor.getAllValues();
        for (int i = sentMessages.size() - 1; i >= 0; i--) {
            MimeMessage msg = sentMessages.get(i);
            if (msg.getAllRecipients() != null
                && msg.getAllRecipients().length > 0
                && recipientEmail.equalsIgnoreCase(msg.getAllRecipients()[0].toString())) {
                String content = String.valueOf(msg.getContent());
                Matcher matcher = OTP_PATTERN.matcher(content);
                if (matcher.find()) {
                    return matcher.group(1);
                }
            }
        }
        throw new AssertionError("No OTP email captured for " + recipientEmail);
    }
}
