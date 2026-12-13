package com.laawe.purchasing.vendor.service.impl;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.common.exception.BusinessException;
import com.laawe.purchasing.common.i18n.Translator;
import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.vendor.dto.request.CreateVendorRequest;
import com.laawe.purchasing.vendor.dto.request.UpdateVendorRequest;
import com.laawe.purchasing.vendor.dto.response.VendorResponse;
import com.laawe.purchasing.vendor.entity.Vendor;
import com.laawe.purchasing.vendor.repository.VendorRepository;
import com.laawe.purchasing.vendor.service.VendorService;
import com.laawe.purchasing.vendor.util.AuditLogPublisher;
import com.laawe.purchasing.vendor.util.GeneralHelper;
import com.laawe.purchasing.vendor.util.LogRequestBuilderHelper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static com.laawe.purchasing.vendor.constant.AppConstant.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class VendorServiceImpl implements VendorService {

    private static final char LIKE_ESCAPE_CHAR = '\\';
    private static final Set<Integer> ALLOWED_STATUSES = Set.of(STATUS_ACTIVE, STATUS_INACTIVE);

    private final VendorRepository vendorRepository;
    private final AuditLogPublisher auditLogPublisher;

    @Override
    @Transactional(readOnly = true)
    public GenericApiResponse<Page<VendorResponse>> getAll(String search, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<Vendor> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.notEqual(root.get("status"), STATUS_DELETED));
            if (StringUtils.hasText(search)) {
                String pattern = "%" + escapeLike(search.trim().toLowerCase()) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE_CHAR),
                        cb.like(cb.lower(root.get("code")), pattern, LIKE_ESCAPE_CHAR),
                        cb.like(cb.lower(root.get("email")), pattern, LIKE_ESCAPE_CHAR)
                ));
            }
            if (status != null && ALLOWED_STATUSES.contains(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<VendorResponse> result = vendorRepository.findAll(spec, pageable).map(this::toResponse);
        return GenericApiResponse.success(result);
    }

    @Override
    @Transactional(readOnly = true)
    public GenericApiResponse<VendorResponse> getByIdf(UUID idf) {
        Vendor vendor = findActiveVendor(idf);
        return GenericApiResponse.success(toResponse(vendor));
    }

    @Override
    @Transactional
    public GenericApiResponse<VendorResponse> create(CreateVendorRequest request, String user) {
        validateStatus(request.getStatus());

        if (vendorRepository.existsByCodeAndStatusNot(request.getCode(), STATUS_DELETED)) {
            throw new BusinessException(ResponseCode.DATA_ALREADY_EXISTS,
                    Translator.toLocale(ResponseCode.DATA_ALREADY_EXISTS.getMessageKey()));
        }
        if (vendorRepository.existsByEmailAndStatusNot(request.getEmail(), STATUS_DELETED)) {
            throw new BusinessException(ResponseCode.DATA_ALREADY_EXISTS,
                    Translator.toLocale(ResponseCode.DATA_ALREADY_EXISTS.getMessageKey()));
        }

        LocalDateTime now = LocalDateTime.now();
        Vendor vendor = Vendor.builder()
                .idf(UUID.randomUUID())
                .code(request.getCode())
                .name(request.getName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .city(request.getCity())
                .country(request.getCountry())
                .status(request.getStatus() != null ? request.getStatus() : STATUS_ACTIVE)
                .createdBy(user)
                .createdAt(now)
                .updatedBy(user)
                .updatedAt(now)
                .build();

        Vendor saved = saveVendor(vendor);
        log.info("VENDOR CREATED WITH IDF {}", saved.getIdf());

        Map<String, Object> newData = new LinkedHashMap<>();
        newData.put(VENDOR_CODE, saved.getCode());
        newData.put(VENDOR_NAME, saved.getName());
        newData.put(VENDOR_EMAIL, saved.getEmail());
        publishAuditLog(LogRequestBuilderHelper.buildDataChangeLog(
                ACTION_VENDOR_CREATED, TABLE_VENDOR, saved.getIdf(), null, newData, user));

        return GenericApiResponse.success(toResponse(saved), "SUCCESSFULLY CREATED VENDOR");
    }

    @Override
    @Transactional
    public GenericApiResponse<VendorResponse> update(UUID idf, UpdateVendorRequest request, String user) {
        validateStatus(request.getStatus());

        Vendor vendor = findActiveVendor(idf);

        if (StringUtils.hasText(request.getCode())
                && vendorRepository.existsByCodeAndIdfNotAndStatusNot(request.getCode(), idf, STATUS_DELETED)) {
            throw new BusinessException(ResponseCode.DATA_ALREADY_EXISTS,
                    Translator.toLocale(ResponseCode.DATA_ALREADY_EXISTS.getMessageKey()));
        }
        if (StringUtils.hasText(request.getEmail())
                && vendorRepository.existsByEmailAndIdfNotAndStatusNot(request.getEmail(), idf, STATUS_DELETED)) {
            throw new BusinessException(ResponseCode.DATA_ALREADY_EXISTS,
                    Translator.toLocale(ResponseCode.DATA_ALREADY_EXISTS.getMessageKey()));
        }

        Map<String, Object> oldData = new LinkedHashMap<>();
        Map<String, Object> newData = new LinkedHashMap<>();

        if (request.getCode() != null && !Objects.equals(vendor.getCode(), request.getCode())) {
            oldData.put(VENDOR_CODE, vendor.getCode());
            newData.put(VENDOR_CODE, request.getCode());
            vendor.setCode(request.getCode());
        }
        if (request.getName() != null && !Objects.equals(vendor.getName(), request.getName())) {
            oldData.put(VENDOR_NAME, vendor.getName());
            newData.put(VENDOR_NAME, request.getName());
            vendor.setName(request.getName());
        }
        if (request.getEmail() != null && !Objects.equals(vendor.getEmail(), request.getEmail())) {
            oldData.put(VENDOR_EMAIL, vendor.getEmail());
            newData.put(VENDOR_EMAIL, request.getEmail());
            vendor.setEmail(request.getEmail());
        }
        if (request.getPhoneNumber() != null && !Objects.equals(vendor.getPhoneNumber(), request.getPhoneNumber())) {
            oldData.put(VENDOR_PHONE_NUMBER, vendor.getPhoneNumber());
            newData.put(VENDOR_PHONE_NUMBER, request.getPhoneNumber());
            vendor.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getAddress() != null && !Objects.equals(vendor.getAddress(), request.getAddress())) {
            oldData.put(VENDOR_ADDRESS, vendor.getAddress());
            newData.put(VENDOR_ADDRESS, request.getAddress());
            vendor.setAddress(request.getAddress());
        }
        if (request.getCity() != null && !Objects.equals(vendor.getCity(), request.getCity())) {
            oldData.put(VENDOR_CITY, vendor.getCity());
            newData.put(VENDOR_CITY, request.getCity());
            vendor.setCity(request.getCity());
        }
        if (request.getCountry() != null && !Objects.equals(vendor.getCountry(), request.getCountry())) {
            oldData.put(VENDOR_COUNTRY, vendor.getCountry());
            newData.put(VENDOR_COUNTRY, request.getCountry());
            vendor.setCountry(request.getCountry());
        }
        if (request.getStatus() != null && !Objects.equals(vendor.getStatus(), request.getStatus())) {
            oldData.put(VENDOR_STATUS, vendor.getStatus());
            newData.put(VENDOR_STATUS, request.getStatus());
            vendor.setStatus(request.getStatus());
        }

        vendor.setUpdatedAt(LocalDateTime.now());
        vendor.setUpdatedBy(user);
        Vendor saved = saveVendor(vendor);
        log.info("VENDOR UPDATED WITH IDF {}", saved.getIdf());

        publishAuditLog(LogRequestBuilderHelper.buildDataChangeLog(
                ACTION_VENDOR_UPDATED, TABLE_VENDOR, saved.getIdf(), oldData, newData, user));

        return GenericApiResponse.success(toResponse(saved), "SUCCESSFULLY UPDATED VENDOR");
    }

    @Override
    @Transactional
    public GenericApiResponse<Void> delete(UUID idf, String user) {
        Vendor vendor = findActiveVendor(idf);

        Integer previousStatus = vendor.getStatus();
        vendor.setStatus(STATUS_DELETED);
        vendor.setUpdatedAt(LocalDateTime.now());
        vendor.setUpdatedBy(user);
        Vendor saved = vendorRepository.save(vendor);
        log.info("VENDOR DELETED WITH IDF {}", saved.getIdf());

        Map<String, Object> oldData = new LinkedHashMap<>();
        oldData.put(VENDOR_STATUS, previousStatus);
        Map<String, Object> newData = new LinkedHashMap<>();
        newData.put(VENDOR_STATUS, STATUS_DELETED);
        publishAuditLog(LogRequestBuilderHelper.buildDataChangeLog(
                ACTION_VENDOR_DELETED, TABLE_VENDOR, saved.getIdf(), oldData, newData, user));

        return GenericApiResponse.success(null, "SUCCESSFULLY DELETED VENDOR");
    }

    private Vendor findActiveVendor(UUID idf) {
        Vendor vendor = vendorRepository.findByIdf(idf)
                .orElseThrow(() -> new BusinessException(ResponseCode.DATA_NOT_FOUND,
                        Translator.toLocale(ResponseCode.DATA_NOT_FOUND.getMessageKey())));
        if (STATUS_DELETED.equals(vendor.getStatus())) {
            throw new BusinessException(ResponseCode.DATA_NOT_FOUND,
                    Translator.toLocale(ResponseCode.DATA_NOT_FOUND.getMessageKey()));
        }
        return vendor;
    }

    private Vendor saveVendor(Vendor vendor) {
        try {
            return vendorRepository.save(vendor);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ResponseCode.DATA_ALREADY_EXISTS,
                    Translator.toLocale(ResponseCode.DATA_ALREADY_EXISTS.getMessageKey()));
        }
    }

    private void validateStatus(Integer status) {
        if (status != null && !ALLOWED_STATUSES.contains(status)) {
            throw new BusinessException(ResponseCode.BAD_REQUEST, "Invalid vendor status");
        }
    }

    private String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private void publishAuditLog(LogRequest logRequest) {
        auditLogPublisher.publish(logRequest);
    }

    private VendorResponse toResponse(Vendor vendor) {
        return new VendorResponse(
                vendor.getIdf(),
                vendor.getCode(),
                vendor.getName(),
                vendor.getEmail(),
                vendor.getPhoneNumber(),
                vendor.getAddress(),
                vendor.getCity(),
                vendor.getCountry(),
                GeneralHelper.extractVendorStatus(vendor.getStatus()),
                vendor.getCreatedBy(),
                vendor.getCreatedAt(),
                vendor.getUpdatedBy(),
                vendor.getUpdatedAt()
        );
    }
}
