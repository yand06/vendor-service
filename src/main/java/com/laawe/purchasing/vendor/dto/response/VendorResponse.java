package com.laawe.purchasing.vendor.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record VendorResponse(
        UUID idf,
        String code,
        String name,
        String email,
        String phoneNumber,
        String address,
        String city,
        String country,
        String status,
        String createdBy,
        LocalDateTime createdAt,
        String updatedBy,
        LocalDateTime updatedAt
) {
}
