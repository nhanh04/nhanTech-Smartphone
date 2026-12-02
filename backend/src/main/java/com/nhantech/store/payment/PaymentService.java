package com.nhantech.store.payment;

import com.nhantech.store.payment.PaymentDtos.PaymentDto;
import com.nhantech.store.payment.PaymentDtos.VnpayIpnResponse;
import com.nhantech.store.payment.PaymentDtos.VnpayPaymentCreatedResponse;
import java.util.List;
import java.util.Map;

public interface PaymentService {

    VnpayPaymentCreatedResponse createVnpayPayment(Long userId, Long orderId, String clientIp);

    VnpayIpnResponse processVnpayIpn(Map<String, String> vnpParams, String clientIp);

    VnpayIpnResponse simulateVnpayIpn(Long userId, String vnpTxnRef, boolean success, String clientIp);

    List<PaymentDto> listPaymentsForOrder(Long userId, Long orderId);
}
