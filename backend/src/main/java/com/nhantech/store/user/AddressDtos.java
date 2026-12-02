package com.nhantech.store.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AddressDtos {

    private AddressDtos() {
    }

    public record AddressDto(
        Long id,
        String recipientName,
        String phone,
        String province,
        String district,
        String ward,
        String streetLine,
        boolean defaultAddress,
        Double latitude,
        Double longitude,
        String locationSource,
        Instant createdAt
    ) {
    }

    public record SaveAddressRequest(
        @NotBlank(message = "Tên người nhận không được để trống")
        @Size(max = 150, message = "Tên người nhận tối đa 150 ký tự")
        String recipientName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        String phone,

        @NotBlank(message = "Tỉnh/Thành phố không được để trống")
        @Size(max = 100, message = "Tỉnh/Thành phố tối đa 100 ký tự")
        String province,

        @Size(max = 100, message = "Quận/Huyện tối đa 100 ký tự")
        String district,

        @NotBlank(message = "Phường/Xã không được để trống")
        @Size(max = 100, message = "Phường/Xã tối đa 100 ký tự")
        String ward,

        @NotBlank(message = "Địa chỉ chi tiết không được để trống")
        @Size(max = 255, message = "Địa chỉ chi tiết tối đa 255 ký tự")
        String streetLine,

        boolean defaultAddress,

        Double latitude,

        Double longitude,

        @Size(max = 20, message = "Nguồn vị trí tối đa 20 ký tự")
        String locationSource
    ) {
    }
}
