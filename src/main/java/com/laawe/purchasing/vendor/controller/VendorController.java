package com.laawe.purchasing.vendor.controller;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.exception.BusinessException;
import com.laawe.purchasing.common.i18n.Translator;
import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.vendor.dto.request.CreateVendorRequest;
import com.laawe.purchasing.vendor.dto.request.UpdateVendorRequest;
import com.laawe.purchasing.vendor.dto.response.VendorResponse;
import com.laawe.purchasing.vendor.service.VendorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

import static com.laawe.purchasing.vendor.constant.AppConstant.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(BASE_API_URL)
@Tag(name = "Vendors", description = "Vendor management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class VendorController {

    private static final Set<String> ALLOWED_ROLES = Set.of(ROLE_ADMIN, ROLE_SUPERUSER);

    private final VendorService vendorService;

    @GetMapping(VENDORS_API)
    @Operation(summary = "List vendors", description = "Return paginated vendors filtered by search text or status.")
    public ResponseEntity<GenericApiResponse<Page<VendorResponse>>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(vendorService.getAll(search, status, page, size));
    }

    @GetMapping(VENDOR_BY_IDF_API)
    @Operation(summary = "Get vendor detail", description = "Return a single vendor by its identifier (idf).")
    public ResponseEntity<GenericApiResponse<VendorResponse>> getByIdf(@PathVariable UUID idf) {
        return ResponseEntity.ok(vendorService.getByIdf(idf));
    }

    @PostMapping(VENDORS_API)
    @Operation(summary = "Create vendor", description = "Create a new vendor. Requires ADMIN or SUPERUSER role.")
    public ResponseEntity<GenericApiResponse<VendorResponse>> create(
            @Parameter(hidden = true) @RequestHeader(name = HEADER_X_USER_ID) String userId,
            @Parameter(hidden = true) @RequestHeader(name = HEADER_X_USER_ROLES, required = false) String userRoles,
            @Valid @RequestBody CreateVendorRequest request
    ) {
        verifyAdminRole(userRoles);
        return ResponseEntity.ok(vendorService.create(request, userId));
    }

    @PutMapping(VENDOR_BY_IDF_API)
    @Operation(summary = "Update vendor", description = "Partially update a vendor. Requires ADMIN or SUPERUSER role.")
    public ResponseEntity<GenericApiResponse<VendorResponse>> update(
            @PathVariable UUID idf,
            @Parameter(hidden = true) @RequestHeader(name = HEADER_X_USER_ID) String userId,
            @Parameter(hidden = true) @RequestHeader(name = HEADER_X_USER_ROLES, required = false) String userRoles,
            @Valid @RequestBody UpdateVendorRequest request
    ) {
        verifyAdminRole(userRoles);
        return ResponseEntity.ok(vendorService.update(idf, request, userId));
    }

    @DeleteMapping(VENDOR_BY_IDF_API)
    @Operation(summary = "Delete vendor", description = "Soft delete a vendor. Requires ADMIN or SUPERUSER role.")
    public ResponseEntity<GenericApiResponse<Void>> delete(
            @PathVariable UUID idf,
            @Parameter(hidden = true) @RequestHeader(name = HEADER_X_USER_ID) String userId,
            @Parameter(hidden = true) @RequestHeader(name = HEADER_X_USER_ROLES, required = false) String userRoles
    ) {
        verifyAdminRole(userRoles);
        return ResponseEntity.ok(vendorService.delete(idf, userId));
    }

    private void verifyAdminRole(String userRoles) {
        if (!StringUtils.hasText(userRoles)) {
            throw new BusinessException(ResponseCode.FORBIDDEN, Translator.toLocale(ResponseCode.FORBIDDEN.getMessageKey()));
        }
        boolean authorized = Arrays.stream(userRoles.split(","))
                .map(String::trim)
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .map(String::toUpperCase)
                .anyMatch(ALLOWED_ROLES::contains);

        if (!authorized) {
            throw new BusinessException(ResponseCode.FORBIDDEN, Translator.toLocale(ResponseCode.FORBIDDEN.getMessageKey()));
        }
    }
}
