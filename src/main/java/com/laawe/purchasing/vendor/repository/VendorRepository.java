package com.laawe.purchasing.vendor.repository;

import com.laawe.purchasing.vendor.entity.Vendor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VendorRepository extends JpaRepository<Vendor, Long>, JpaSpecificationExecutor<Vendor> {

    Optional<Vendor> findByIdf(UUID idf);

    boolean existsByCodeAndStatusNot(String code, Integer status);

    boolean existsByEmailAndStatusNot(String email, Integer status);

    boolean existsByCodeAndIdfNotAndStatusNot(String code, UUID idf, Integer status);

    boolean existsByEmailAndIdfNotAndStatusNot(String email, UUID idf, Integer status);
}
