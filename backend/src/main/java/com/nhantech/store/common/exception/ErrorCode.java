package com.nhantech.store.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Application-wide error codes mapped to HTTP statuses.
 */
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Dữ liệu đầu vào không hợp lệ"),
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "Yêu cầu không hợp lệ"),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "Email đã được sử dụng"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập hoặc phiên đã hết hạn"),
    ACCOUNT_NOT_VERIFIED(HttpStatus.FORBIDDEN, "Tài khoản chưa xác minh email"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Tài khoản đang bị khóa"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này"),
    INVALID_OTP(HttpStatus.BAD_REQUEST, "Mã xác minh không hợp lệ"),
    OTP_EXPIRED(HttpStatus.BAD_REQUEST, "Mã xác minh đã hết hạn"),
    OTP_MAX_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Bạn đã nhập sai mã quá số lần quy định"),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Thao tác quá nhanh, vui lòng thử lại sau"),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "Token không hợp lệ hoặc đã bị thu hồi"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu yêu cầu"),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT, "Dữ liệu đã tồn tại trong hệ thống"),
    SKU_ALREADY_EXISTS(HttpStatus.CONFLICT, "Mã SKU đã tồn tại"),
    NEGATIVE_STOCK_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "Số lượng tồn kho không được âm hoặc nhỏ hơn số đang giữ"),
    INSUFFICIENT_STOCK(HttpStatus.BAD_REQUEST, "Số lượng sản phẩm trong kho không đủ"),
    PRODUCT_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "Sản phẩm hoặc biến thể hiện không còn bán"),
    VARIANT_DISCONTINUED(HttpStatus.BAD_REQUEST, "Biến thể sản phẩm đã ngừng kinh doanh"),
    EMPTY_CART(HttpStatus.BAD_REQUEST, "Giỏ hàng đang trống"),
    ORDER_CANNOT_CANCEL(HttpStatus.CONFLICT, "Đơn hàng không thể hủy ở trạng thái hiện tại"),
    ORDER_INVALID_TRANSITION(HttpStatus.CONFLICT, "Không thể chuyển sang trạng thái đơn hàng yêu cầu"),
    PAYMENT_INVALID_STATE(HttpStatus.CONFLICT, "Trạng thái đơn hàng không hợp lệ để thanh toán"),
    INVALID_PAYMENT_SIGNATURE(HttpStatus.BAD_REQUEST, "Chữ ký thanh toán không hợp lệ"),
    INVALID_FILE_UPLOAD(HttpStatus.BAD_REQUEST, "Tệp tải lên không hợp lệ"),
    LAST_ADMIN_PROTECTED(HttpStatus.CONFLICT, "Không thể khóa hoặc tước quyền quản trị viên cuối cùng"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
