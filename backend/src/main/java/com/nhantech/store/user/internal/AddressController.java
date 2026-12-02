package com.nhantech.store.user.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.user.AddressDtos.AddressDto;
import com.nhantech.store.user.AddressDtos.SaveAddressRequest;
import com.nhantech.store.user.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/addresses")
@Tag(name = "User Addresses", description = "Sổ địa chỉ giao hàng của khách hàng (UC-08)")
class AddressController {

    private final AddressService addressService;

    AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    @Operation(summary = "Danh sách địa chỉ giao hàng của tôi")
    public ApiResponse<List<AddressDto>> listMyAddresses() {
        return ApiResponse.ok(addressService.listMyAddresses(SecurityUtils.requireUserId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Thêm địa chỉ giao hàng mới")
    public ApiResponse<AddressDto> createAddress(@Valid @RequestBody SaveAddressRequest request) {
        return ApiResponse.ok(
            "Đã thêm địa chỉ giao hàng",
            addressService.createAddress(SecurityUtils.requireUserId(), request)
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật địa chỉ giao hàng")
    public ApiResponse<AddressDto> updateAddress(
        @PathVariable Long id,
        @Valid @RequestBody SaveAddressRequest request
    ) {
        return ApiResponse.ok(
            "Đã cập nhật địa chỉ giao hàng",
            addressService.updateAddress(SecurityUtils.requireUserId(), id, request)
        );
    }

    @PatchMapping("/{id}/default")
    @Operation(summary = "Đặt làm địa chỉ mặc định")
    public ApiResponse<AddressDto> setDefaultAddress(@PathVariable Long id) {
        return ApiResponse.ok(
            "Đã đặt làm địa chỉ mặc định",
            addressService.setDefaultAddress(SecurityUtils.requireUserId(), id)
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa địa chỉ giao hàng")
    public ApiResponse<Void> deleteAddress(@PathVariable Long id) {
        addressService.deleteAddress(SecurityUtils.requireUserId(), id);
        return ApiResponse.ok("Đã xóa địa chỉ giao hàng", null);
    }
}
