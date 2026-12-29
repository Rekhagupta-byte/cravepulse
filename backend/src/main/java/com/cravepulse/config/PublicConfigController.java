package com.cravepulse.config;

import com.cravepulse.common.ApiResponse;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/config")
public class PublicConfigController {
    @Value("${app.order.delivery-fee:30.00}") private BigDecimal deliveryFee;
    @Value("${app.order.tax-rate:0.05}") private BigDecimal taxRate;
    @Value("${app.currency:INR}") private String currency;
    @Value("${app.brand-name:CravePulse}") private String brandName;

    @GetMapping("/public")
    public ApiResponse<Map<String, Object>> publicConfig() {
        return ApiResponse.ok(Map.of("deliveryFee", deliveryFee, "taxRate", taxRate,
                "currency", currency, "brandName", brandName));
    }
}

