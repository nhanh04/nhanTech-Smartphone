package com.nhantech.store.payment.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.order.OrderCancelledEvent;
import com.nhantech.store.order.OrderDtos.OrderPaymentView;
import com.nhantech.store.order.OrderPaymentPort;
import com.nhantech.store.order.OrderStatus;
import com.nhantech.store.order.PaymentMethod;
import com.nhantech.store.order.PaymentStatus;
import com.nhantech.store.payment.PaymentDtos.PaymentDto;
import com.nhantech.store.payment.PaymentDtos.VnpayIpnResponse;
import com.nhantech.store.payment.PaymentDtos.VnpayPaymentCreatedResponse;
import com.nhantech.store.payment.PaymentService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PaymentServiceImpl implements PaymentService {

    private static final DateTimeFormatter VNPAY_DATE =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final PaymentRepository paymentRepository;
    private final OrderPaymentPort orderPaymentPort;
    private final AuditService auditService;

    private final String tmnCode;
    private final String hashSecret;
    private final String payUrl;
    private final String returnUrl;
    private final boolean devSimulatorEnabled;

    PaymentServiceImpl(
        PaymentRepository paymentRepository,
        OrderPaymentPort orderPaymentPort,
        AuditService auditService,
        @Value("${app.vnpay.tmn-code:NHANTECH_SANDBOX}") String tmnCode,
        @Value("${app.vnpay.hash-secret:nhantech-vnpay-sandbox-secret-key-2026}") String hashSecret,
        @Value("${app.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}") String payUrl,
        @Value("${app.vnpay.return-url:http://localhost:5173/thanh-toan/vnpay-return}") String returnUrl,
        @Value("${app.vnpay.dev-simulator-enabled:true}") boolean devSimulatorEnabled
    ) {
        this.paymentRepository = paymentRepository;
        this.orderPaymentPort = orderPaymentPort;
        this.auditService = auditService;
        this.tmnCode = tmnCode;
        this.hashSecret = hashSecret;
        this.payUrl = payUrl;
        this.returnUrl = returnUrl;
        this.devSimulatorEnabled = devSimulatorEnabled;
    }

    @Override
    @Transactional
    public VnpayPaymentCreatedResponse createVnpayPayment(Long userId, Long orderId, String clientIp) {
        OrderPaymentView order = orderPaymentPort.findForPayment(orderId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (!order.userId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền thanh toán đơn hàng này");
        }
        if (order.paymentMethod() != PaymentMethod.VNPAY) {
            throw new AppException(ErrorCode.PAYMENT_INVALID_STATE, "Đơn hàng không sử dụng phương thức VNPay");
        }
        if (order.status() != OrderStatus.PENDING || order.paymentStatus() == PaymentStatus.PAID) {
            throw new AppException(ErrorCode.PAYMENT_INVALID_STATE);
        }

        String txnRef = order.orderCode() + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();

        PaymentEntity payment = new PaymentEntity();
        payment.setOrderId(order.orderId());
        payment.setOrderCode(order.orderCode());
        payment.setPaymentMethod(PaymentMethod.VNPAY);
        payment.setAmount(order.totalAmount());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setVnpTxnRef(txnRef);
        PaymentEntity saved = paymentRepository.save(payment);

        orderPaymentPort.markPaymentPending(order.orderId());

        Instant now = Instant.now();
        Instant expireAt = order.reservationExpiresAt() != null
            ? order.reservationExpiresAt()
            : now.plus(15, ChronoUnit.MINUTES);

        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", "2.1.0");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_TmnCode", tmnCode);
        vnpParams.put("vnp_Amount", String.valueOf(order.totalAmount().multiply(BigDecimal.valueOf(100)).longValue()));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", txnRef);
        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang " + order.orderCode());
        vnpParams.put("vnp_OrderType", "other");
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", returnUrl);
        vnpParams.put("vnp_IpAddr", clientIp != null ? clientIp : "127.0.0.1");
        vnpParams.put("vnp_CreateDate", VNPAY_DATE.format(now));
        vnpParams.put("vnp_ExpireDate", VNPAY_DATE.format(expireAt));

        String paymentUrl = payUrl + "?" + VnpayCryptoUtils.buildSignedQuery(vnpParams, hashSecret);

        auditService.record(AuditCommand.success(
            userId,
            null,
            "VNPAY_PAYMENT_CREATED",
            "PAYMENT",
            txnRef,
            "orderCode=" + order.orderCode() + ", amount=" + order.totalAmount(),
            clientIp
        ));

        return new VnpayPaymentCreatedResponse(
            saved.getId(),
            order.orderId(),
            order.orderCode(),
            txnRef,
            order.totalAmount(),
            paymentUrl,
            devSimulatorEnabled
        );
    }

    @Override
    @Transactional
    public VnpayIpnResponse processVnpayIpn(Map<String, String> vnpParams, String clientIp) {
        if (!VnpayCryptoUtils.verifySignature(vnpParams, hashSecret)) {
            auditService.record(AuditCommand.failure(
                null,
                "VNPAY_IPN",
                "PAYMENT_IPN_INVALID_SIGNATURE",
                "PAYMENT",
                vnpParams.getOrDefault("vnp_TxnRef", "UNKNOWN"),
                "Rejected VNPay IPN due to invalid HMAC-SHA512 signature",
                clientIp
            ));
            return new VnpayIpnResponse("97", "Invalid Checksum");
        }

        String txnRef = vnpParams.get("vnp_TxnRef");
        PaymentEntity payment = paymentRepository.findByVnpTxnRef(txnRef).orElse(null);
        if (payment == null) {
            return new VnpayIpnResponse("01", "Order not Found");
        }

        long expectedAmountVnd100 = payment.getAmount().multiply(BigDecimal.valueOf(100)).longValue();
        long receivedAmount;
        try {
            receivedAmount = Long.parseLong(vnpParams.getOrDefault("vnp_Amount", "0"));
        } catch (NumberFormatException ex) {
            return new VnpayIpnResponse("04", "Invalid Amount");
        }
        if (receivedAmount != expectedAmountVnd100) {
            return new VnpayIpnResponse("04", "Invalid Amount");
        }

        // BR-07 / TC-08: Idempotent IPN handling
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.REFUND_REQUIRED) {
            return new VnpayIpnResponse("02", "Order already confirmed");
        }

        String responseCode = vnpParams.getOrDefault("vnp_ResponseCode", "");
        String transactionStatus = vnpParams.getOrDefault("vnp_TransactionStatus", responseCode);
        payment.setVnpTransactionNo(vnpParams.get("vnp_TransactionNo"));
        payment.setVnpResponseCode(responseCode);
        payment.setVnpPayDate(vnpParams.get("vnp_PayDate"));
        payment.setLastIpnPayload(vnpParams.toString());

        if ("00".equals(responseCode) && "00".equals(transactionStatus)) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidAt(Instant.now());
            paymentRepository.save(payment);
            orderPaymentPort.markPaymentSucceeded(payment.getOrderId(), txnRef, clientIp);
            return new VnpayIpnResponse("00", "Confirm Success");
        }

        payment.setStatus(PaymentStatus.FAILED);
        paymentRepository.save(payment);
        orderPaymentPort.markPaymentFailed(payment.getOrderId(), "VNPay code=" + responseCode);
        return new VnpayIpnResponse("00", "Confirm Success");
    }

    @Override
    @Transactional
    public VnpayIpnResponse simulateVnpayIpn(Long userId, String vnpTxnRef, boolean success, String clientIp) {
        if (!devSimulatorEnabled) {
            throw new AppException(ErrorCode.FORBIDDEN, "Tính năng mô phỏng VNPay đã tắt");
        }
        PaymentEntity payment = paymentRepository.findByVnpTxnRef(vnpTxnRef)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy giao dịch VNPay"));
        OrderPaymentView order = orderPaymentPort.findForPayment(payment.getOrderId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (!order.userId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        Map<String, String> params = new HashMap<>();
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", String.valueOf(payment.getAmount().multiply(BigDecimal.valueOf(100)).longValue()));
        params.put("vnp_TxnRef", vnpTxnRef);
        params.put("vnp_OrderInfo", "Thanh toan don hang " + payment.getOrderCode());
        params.put("vnp_ResponseCode", success ? "00" : "24");
        params.put("vnp_TransactionStatus", success ? "00" : "02");
        params.put("vnp_TransactionNo", "SIM" + System.currentTimeMillis());
        params.put("vnp_PayDate", VNPAY_DATE.format(Instant.now()));
        String canonical = VnpayCryptoUtils.buildCanonicalHashData(params);
        params.put("vnp_SecureHash", VnpayCryptoUtils.hmacSha512(hashSecret, canonical));

        return processVnpayIpn(params, clientIp);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentDto> listPaymentsForOrder(Long userId, Long orderId) {
        OrderPaymentView order = orderPaymentPort.findForPayment(orderId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (!order.userId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
            .map(p -> new PaymentDto(
                p.getId(),
                p.getOrderId(),
                p.getOrderCode(),
                p.getPaymentMethod(),
                p.getAmount(),
                p.getStatus(),
                p.getVnpTxnRef(),
                p.getVnpTransactionNo(),
                p.getVnpResponseCode(),
                p.getPaidAt(),
                p.getCreatedAt()
            ))
            .toList();
    }

    @EventListener
    @Transactional
    void onOrderCancelled(OrderCancelledEvent event) {
        List<PaymentEntity> payments = paymentRepository.findByOrderIdOrderByCreatedAtDesc(event.orderId());
        for (PaymentEntity p : payments) {
            if (p.getStatus() == PaymentStatus.PENDING || p.getStatus() == PaymentStatus.UNPAID) {
                p.setStatus(PaymentStatus.CANCELLED);
                paymentRepository.save(p);
            } else if (p.getStatus() == PaymentStatus.PAID) {
                p.setStatus(PaymentStatus.REFUND_REQUIRED);
                paymentRepository.save(p);
            }
        }
    }
}
