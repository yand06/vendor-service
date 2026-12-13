package com.laawe.purchasing.vendor.service;

import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.vendor.dto.request.CreateVendorRequest;
import com.laawe.purchasing.vendor.dto.request.UpdateVendorRequest;
import com.laawe.purchasing.vendor.dto.response.VendorResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface VendorService {

    GenericApiResponse<Page<VendorResponse>> getAll(String search, Integer status, int page, int size);

    GenericApiResponse<VendorResponse> getByIdf(UUID idf);

    GenericApiResponse<VendorResponse> create(CreateVendorRequest request, String user);

    GenericApiResponse<VendorResponse> update(UUID idf, UpdateVendorRequest request, String user);

    GenericApiResponse<Void> delete(UUID idf, String user);
}
