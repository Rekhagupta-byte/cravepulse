package com.cravepulse.user;

import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressDtos.AddressResponse> list(Long userId) {
        return addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(userId)
                .stream()
                .map(AddressDtos.AddressResponse::from)
                .toList();
    }

    @Transactional
    public AddressDtos.AddressResponse create(Long userId, AddressDtos.AddressRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        boolean makeDefault = req.isDefault() || addressRepository.countByUserId(userId) == 0;
        if (makeDefault) {
            addressRepository.clearDefaultForUser(userId);
        }

        Address address = new Address();
        address.setUser(user);
        applyFields(address, req);
        address.setDefault(makeDefault);

        return AddressDtos.AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public AddressDtos.AddressResponse update(Long userId, Long addressId, AddressDtos.AddressRequest req) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> ApiException.notFound("Address not found"));

        if (req.isDefault() && !address.isDefault()) {
            addressRepository.clearDefaultForUser(userId);
            address.setDefault(true);
        }
        applyFields(address, req);
        return AddressDtos.AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public void delete(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> ApiException.notFound("Address not found"));
        addressRepository.delete(address);
    }

    @Transactional
    public AddressDtos.AddressResponse setDefault(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> ApiException.notFound("Address not found"));
        addressRepository.clearDefaultForUser(userId);
        address.setDefault(true);
        return AddressDtos.AddressResponse.from(addressRepository.save(address));
    }

    private void applyFields(Address address, AddressDtos.AddressRequest req) {
        address.setLabel(req.getLabel().trim());
        address.setLine1(req.getLine1().trim());
        address.setLine2(req.getLine2() != null ? req.getLine2().trim() : null);
        address.setCity(req.getCity().trim());
        address.setState(req.getState().trim());
        address.setPostalCode(req.getPostalCode().trim());
    }
}
