package com.cravepulse.user;

import com.cravepulse.auth.UserPrincipal;
import com.cravepulse.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AddressDtos.AddressResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(addressService.list(principal.getId())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AddressDtos.AddressResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AddressDtos.AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Address saved", addressService.create(principal.getId(), request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AddressDtos.AddressResponse>> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AddressDtos.AddressRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Address updated",
                addressService.update(principal.getId(), id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        addressService.delete(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Address deleted", null));
    }

    @PatchMapping("/{id}/default")
    public ResponseEntity<ApiResponse<AddressDtos.AddressResponse>> setDefault(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Default address updated",
                addressService.setDefault(principal.getId(), id)));
    }
}
