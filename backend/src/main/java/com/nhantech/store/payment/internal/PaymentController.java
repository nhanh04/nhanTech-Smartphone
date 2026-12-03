package com.nhantech.store.payment.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.payment.PaymentDtos.CreateVnpayPaymentRequest;
import com.nhantech.store.payment.PaymentDtos.PaymentDto;
import com.nhantech.store.payment.PaymentDtos.SimulateVnpayIpnRequest;
import com.nhantech.store.payment.PaymentDtos.VnpayIpnResponse;
import com.nhantech.store.payment.PaymentDtos.VnpayPaymentCreatedResponse;
import com.nhantech.store.payment.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "Thanh toán VNPay Sandbox và Webhook IPN (UC-10, BR-06, BR-07)")
class PaymentController {

    private final PaymentService paymentService;

    PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/vnpay/create")
    @PreAuthorize("!hasRole('ADMIN')")
    @Operation(summary = "Khởi tạo yêu cầu thanh toán VNPay Sandbox cho đơn hàng")
    public ApiResponse<VnpayPaymentCreatedResponse> createVnpayPayment(
        @Valid @RequestBody CreateVnpayPaymentRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Khởi tạo giao dịch VNPay thành công",
            paymentService.createVnpayPayment(SecurityUtils.requireUserId(), request.orderId(), http.getRemoteAddr())
        );
    }

    @GetMapping("/vnpay/ipn")
    @Operation(summary = "VNPay IPN Callback (GET) — xác minh chữ ký HMAC-SHA512 và idempotent")
    public VnpayIpnResponse handleVnpayIpnGet(
        @RequestParam Map<String, String> params,
        HttpServletRequest http
    ) {
        return paymentService.processVnpayIpn(params, http.getRemoteAddr());
    }

    @PostMapping("/vnpay/ipn")
    @Operation(summary = "VNPay IPN Callback (POST) — xác minh chữ ký HMAC-SHA512 và idempotent")
    public VnpayIpnResponse handleVnpayIpnPost(
        @RequestParam Map<String, String> params,
        HttpServletRequest http
    ) {
        return paymentService.processVnpayIpn(params, http.getRemoteAddr());
    }

    @PostMapping("/vnpay/simulate-ipn")
    @PreAuthorize("!hasRole('ADMIN')")
    @Operation(summary = "Mô phỏng IPN hợp lệ trong môi trường dev/sandbox (chỉ bật khi dev-simulator-enabled=true)")
    public ApiResponse<VnpayIpnResponse> simulateIpn(
        @Valid @RequestBody SimulateVnpayIpnRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Đã gửi mô phỏng IPN qua đường xác minh chữ ký chuẩn",
            paymentService.simulateVnpayIpn(
                SecurityUtils.requireUserId(),
                request.vnpTxnRef(),
                request.success(),
                http.getRemoteAddr()
            )
        );
    }

    @GetMapping("/orders/{orderId}")
    @PreAuthorize("!hasRole('ADMIN')")
    @Operation(summary = "Lịch sử giao dịch thanh toán của đơn hàng")
    public ApiResponse<List<PaymentDto>> listPayments(@PathVariable Long orderId) {
        return ApiResponse.ok(paymentService.listPaymentsForOrder(SecurityUtils.requireUserId(), orderId));
    }
}
