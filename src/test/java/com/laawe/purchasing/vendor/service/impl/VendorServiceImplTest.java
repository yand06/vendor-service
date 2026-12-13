package com.laawe.purchasing.vendor.service.impl;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.common.exception.BusinessException;
import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.vendor.dto.request.CreateVendorRequest;
import com.laawe.purchasing.vendor.dto.request.UpdateVendorRequest;
import com.laawe.purchasing.vendor.dto.response.VendorResponse;
import com.laawe.purchasing.vendor.entity.Vendor;
import com.laawe.purchasing.vendor.repository.VendorRepository;
import com.laawe.purchasing.vendor.util.AuditLogPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static com.laawe.purchasing.vendor.constant.AppConstant.STATUS_DELETED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendorServiceImplTest {

    @Mock
    private VendorRepository vendorRepository;

    @Mock
    private AuditLogPublisher auditLogPublisher;

    @InjectMocks
    private VendorServiceImpl vendorService;

    @Test
    void createRejectsDuplicateCode() {
        when(vendorRepository.existsByCodeAndStatusNot("VND-001", STATUS_DELETED)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> vendorService.create(createRequest(), "user-1"));

        assertEquals(ResponseCode.DATA_ALREADY_EXISTS, ex.getResponseCode());
        verify(vendorRepository, never()).save(any());
        verifyNoInteractions(auditLogPublisher);
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(vendorRepository.existsByCodeAndStatusNot("VND-001", STATUS_DELETED)).thenReturn(false);
        when(vendorRepository.existsByEmailAndStatusNot("alpha@example.com", STATUS_DELETED)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> vendorService.create(createRequest(), "user-1"));

        assertEquals(ResponseCode.DATA_ALREADY_EXISTS, ex.getResponseCode());
        verify(vendorRepository, never()).save(any());
    }

    @Test
    void createRejectsInvalidStatus() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> vendorService.create(createRequest(3), "user-1"));

        assertEquals(ResponseCode.BAD_REQUEST, ex.getResponseCode());
        verifyNoInteractions(vendorRepository, auditLogPublisher);
    }

    @Test
    void createSavesAndReturnsResponseWithGeneratedIdf() {
        when(vendorRepository.existsByCodeAndStatusNot("VND-001", STATUS_DELETED)).thenReturn(false);
        when(vendorRepository.existsByEmailAndStatusNot("alpha@example.com", STATUS_DELETED)).thenReturn(false);
        when(vendorRepository.save(any(Vendor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GenericApiResponse<VendorResponse> response = vendorService.create(createRequest(), "user-1");

        assertNotNull(response.getData().idf());
        assertEquals("VND-001", response.getData().code());
        assertEquals("ACTIVE", response.getData().status());
        assertEquals("user-1", response.getData().createdBy());
        verify(vendorRepository).save(any(Vendor.class));
        verify(auditLogPublisher).publish(any(LogRequest.class));
    }

    @Test
    void getByIdfThrowsDataNotFoundWhenRepositoryEmpty() {
        UUID idf = UUID.randomUUID();
        when(vendorRepository.findByIdf(idf)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> vendorService.getByIdf(idf));

        assertEquals(ResponseCode.DATA_NOT_FOUND, ex.getResponseCode());
    }

    @Test
    void getByIdfThrowsDataNotFoundForDeletedVendor() {
        UUID idf = UUID.randomUUID();
        when(vendorRepository.findByIdf(idf)).thenReturn(Optional.of(vendor(idf, 3)));

        BusinessException ex = assertThrows(BusinessException.class, () -> vendorService.getByIdf(idf));

        assertEquals(ResponseCode.DATA_NOT_FOUND, ex.getResponseCode());
    }

    @Test
    void updateRejectsDuplicateCodeFromAnotherVendor() {
        UUID idf = UUID.randomUUID();
        Vendor vendor = vendor(idf, 1);
        when(vendorRepository.findByIdf(idf)).thenReturn(Optional.of(vendor));
        when(vendorRepository.existsByCodeAndIdfNotAndStatusNot("VND-002", idf, STATUS_DELETED)).thenReturn(true);

        UpdateVendorRequest request = UpdateVendorRequest.builder().code("VND-002").build();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> vendorService.update(idf, request, "user-1"));

        assertEquals(ResponseCode.DATA_ALREADY_EXISTS, ex.getResponseCode());
        verify(vendorRepository, never()).save(any());
    }

    @Test
    void updateRejectsDuplicateEmailFromAnotherVendor() {
        UUID idf = UUID.randomUUID();
        Vendor vendor = vendor(idf, 1);
        when(vendorRepository.findByIdf(idf)).thenReturn(Optional.of(vendor));
        when(vendorRepository.existsByEmailAndIdfNotAndStatusNot("beta@example.com", idf, STATUS_DELETED)).thenReturn(true);

        UpdateVendorRequest request = UpdateVendorRequest.builder().email("beta@example.com").build();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> vendorService.update(idf, request, "user-1"));

        assertEquals(ResponseCode.DATA_ALREADY_EXISTS, ex.getResponseCode());
        verify(vendorRepository, never()).save(any());
    }

    @Test
    void updateRejectsInvalidStatus() {
        UUID idf = UUID.randomUUID();
        UpdateVendorRequest request = UpdateVendorRequest.builder().status(3).build();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> vendorService.update(idf, request, "user-1"));

        assertEquals(ResponseCode.BAD_REQUEST, ex.getResponseCode());
        verifyNoInteractions(vendorRepository, auditLogPublisher);
    }

    @Test
    void updateSavesChangesAndPublishesAudit() {
        UUID idf = UUID.randomUUID();
        Vendor vendor = vendor(idf, 1);
        when(vendorRepository.findByIdf(idf)).thenReturn(Optional.of(vendor));
        when(vendorRepository.existsByCodeAndIdfNotAndStatusNot("VND-002", idf, STATUS_DELETED)).thenReturn(false);
        when(vendorRepository.existsByEmailAndIdfNotAndStatusNot("beta@example.com", idf, STATUS_DELETED)).thenReturn(false);
        when(vendorRepository.save(any(Vendor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateVendorRequest request = UpdateVendorRequest.builder()
                .code("VND-002")
                .name("PT Beta")
                .email("beta@example.com")
                .status(2)
                .build();

        GenericApiResponse<VendorResponse> response = vendorService.update(idf, request, "user-2");

        assertEquals("VND-002", response.getData().code());
        assertEquals("PT Beta", response.getData().name());
        assertEquals("beta@example.com", response.getData().email());
        assertEquals("INACTIVE", response.getData().status());
        assertEquals("user-2", response.getData().updatedBy());
        verify(vendorRepository).save(vendor);
        verify(auditLogPublisher).publish(any(LogRequest.class));
    }

    @Test
    void deleteSetsStatusDeletedAndAuditsPreviousStatus() {
        UUID idf = UUID.randomUUID();
        Vendor vendor = vendor(idf, 2);
        when(vendorRepository.findByIdf(idf)).thenReturn(Optional.of(vendor));
        when(vendorRepository.save(any(Vendor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        vendorService.delete(idf, "user-1");

        assertEquals(3, vendor.getStatus());
        assertEquals("user-1", vendor.getUpdatedBy());
        assertNotNull(vendor.getUpdatedAt());
        verify(vendorRepository).save(vendor);

        ArgumentCaptor<LogRequest> captor = ArgumentCaptor.forClass(LogRequest.class);
        verify(auditLogPublisher).publish(captor.capture());
        LogRequest logRequest = captor.getValue();
        assertEquals("VENDOR_DELETED", logRequest.getAuditLogAction());
        assertEquals(2, logRequest.getAuditLogOldData().get("vendor_status"));
        assertEquals(3, logRequest.getAuditLogNewData().get("vendor_status"));
    }

    private CreateVendorRequest createRequest() {
        return createRequest(null);
    }

    private CreateVendorRequest createRequest(Integer status) {
        return CreateVendorRequest.builder()
                .code("VND-001")
                .name("PT Alpha")
                .email("alpha@example.com")
                .phoneNumber("08123456789")
                .address("Jl. Alpha No. 1")
                .city("Jakarta")
                .country("Indonesia")
                .status(status)
                .build();
    }

    private Vendor vendor(UUID idf, Integer status) {
        return Vendor.builder()
                .id(1L)
                .idf(idf)
                .code("VND-001")
                .name("PT Alpha")
                .email("alpha@example.com")
                .status(status)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
