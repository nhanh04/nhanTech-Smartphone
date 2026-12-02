package com.nhantech.store.user;

import com.nhantech.store.user.AddressDtos.AddressDto;
import com.nhantech.store.user.AddressDtos.SaveAddressRequest;
import java.util.List;
import java.util.Optional;

public interface AddressService {

    List<AddressDto> listMyAddresses(Long userId);

    Optional<AddressDto> findAddressOwnedByUser(Long userId, Long addressId);

    AddressDto createAddress(Long userId, SaveAddressRequest request);

    AddressDto updateAddress(Long userId, Long addressId, SaveAddressRequest request);

    AddressDto setDefaultAddress(Long userId, Long addressId);

    void deleteAddress(Long userId, Long addressId);
}
