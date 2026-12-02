package com.nhantech.store.user.internal;

import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.user.AddressDtos.AddressDto;
import com.nhantech.store.user.AddressDtos.SaveAddressRequest;
import com.nhantech.store.user.AddressService;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;

    AddressServiceImpl(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressDto> listMyAddresses(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream()
            .map(this::toDto)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AddressDto> findAddressOwnedByUser(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId).map(this::toDto);
    }

    @Override
    @Transactional
    public AddressDto createAddress(Long userId, SaveAddressRequest request) {
        List<AddressEntity> existing = addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId);
        boolean shouldBeDefault = request.defaultAddress() || existing.isEmpty();
        if (shouldBeDefault && !existing.isEmpty()) {
            addressRepository.clearDefaultForUser(userId);
        }

        AddressEntity entity = new AddressEntity();
        entity.setUserId(userId);
        applyFields(entity, request);
        entity.setDefaultAddress(shouldBeDefault);

        return toDto(addressRepository.save(entity));
    }

    @Override
    @Transactional
    public AddressDto updateAddress(Long userId, Long addressId, SaveAddressRequest request) {
        AddressEntity entity = findOwnedOrForbidden(userId, addressId);

        if (request.defaultAddress() && !entity.isDefaultAddress()) {
            addressRepository.clearDefaultForUser(userId);
            entity.setDefaultAddress(true);
        }
        applyFields(entity, request);
        return toDto(addressRepository.save(entity));
    }

    @Override
    @Transactional
    public AddressDto setDefaultAddress(Long userId, Long addressId) {
        AddressEntity entity = findOwnedOrForbidden(userId, addressId);
        addressRepository.clearDefaultForUser(userId);
        entity.setDefaultAddress(true);
        return toDto(addressRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        AddressEntity entity = findOwnedOrForbidden(userId, addressId);
        boolean wasDefault = entity.isDefaultAddress();
        addressRepository.delete(entity);

        if (wasDefault) {
            List<AddressEntity> remaining = addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId);
            if (!remaining.isEmpty()) {
                remaining.get(0).setDefaultAddress(true);
                addressRepository.save(remaining.get(0));
            }
        }
    }

    private AddressEntity findOwnedOrForbidden(Long userId, Long addressId) {
        AddressEntity entity = addressRepository.findById(addressId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy địa chỉ"));
        if (!entity.getUserId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền thao tác địa chỉ này");
        }
        return entity;
    }

    private void applyFields(AddressEntity entity, SaveAddressRequest request) {
        entity.setRecipientName(request.recipientName().trim());
        entity.setPhone(request.phone().trim());
        entity.setProvince(request.province().trim());
        entity.setDistrict(request.district() == null ? "" : request.district().trim());
        entity.setWard(request.ward().trim());
        entity.setStreetLine(request.streetLine().trim());
        entity.setLatitude(request.latitude());
        entity.setLongitude(request.longitude());
        String source = "GPS".equalsIgnoreCase(request.locationSource()) ? "GPS" : "MANUAL";
        entity.setLocationSource(source);
    }

    private AddressDto toDto(AddressEntity a) {
        return new AddressDto(
            a.getId(),
            a.getRecipientName(),
            a.getPhone(),
            a.getProvince(),
            a.getDistrict(),
            a.getWard(),
            a.getStreetLine(),
            a.isDefaultAddress(),
            a.getLatitude(),
            a.getLongitude(),
            a.getLocationSource(),
            a.getCreatedAt()
        );
    }
}
