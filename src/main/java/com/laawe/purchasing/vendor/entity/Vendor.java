package com.laawe.purchasing.vendor.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

import static com.laawe.purchasing.vendor.constant.AppConstant.*;

@Entity
@Table(name = TABLE_VENDOR, schema = PUBLIC)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vendor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = VENDOR_ID)
    private Long id;

    @Column(name = VENDOR_IDF, unique = true, nullable = false)
    private UUID idf;

    @Column(name = VENDOR_CODE, unique = true, nullable = false, length = 50)
    private String code;

    @Column(name = VENDOR_NAME, nullable = false, length = 255)
    private String name;

    @Column(name = VENDOR_EMAIL, unique = true, nullable = false, length = 255)
    private String email;

    @Column(name = VENDOR_PHONE_NUMBER, length = 50)
    private String phoneNumber;

    @Column(name = VENDOR_ADDRESS, columnDefinition = TEXT)
    private String address;

    @Column(name = VENDOR_CITY, length = 100)
    private String city;

    @Column(name = VENDOR_COUNTRY, length = 100)
    private String country;

    @Column(name = VENDOR_STATUS)
    private Integer status;

    @Column(name = VENDOR_CREATED_BY, length = 255)
    private String createdBy;

    @Column(name = VENDOR_CREATED_AT, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = VENDOR_UPDATED_BY, length = 255)
    private String updatedBy;

    @Column(name = VENDOR_UPDATED_AT)
    private LocalDateTime updatedAt;
}
