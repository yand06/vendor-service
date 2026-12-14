package com.laawe.purchasing.vendor.controller;

import com.laawe.purchasing.common.constant.GatewayHeaders;
import com.laawe.purchasing.common.exception.GlobalExceptionHandler;
import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.common.security.GatewayHeaderAuthenticationFilter;
import com.laawe.purchasing.vendor.config.SecurityConfig;
import com.laawe.purchasing.vendor.config.SecurityExceptionHandler;
import com.laawe.purchasing.vendor.dto.response.VendorResponse;
import com.laawe.purchasing.vendor.service.VendorService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = VendorController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, SecurityExceptionHandler.class})
@ActiveProfiles("test")
class VendorControllerTest {

    private static final String GATEWAY_SECRET = "test-gateway-secret";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VendorService vendorService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createWithoutAdminRoleReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/vendor/vendors")
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("06"));
    }

    @Test
    void createWithAdminRoleReturnsOk() throws Exception {
        when(vendorService.create(any(), eq("user-1")))
                .thenReturn(GenericApiResponse.success(vendorResponse(), "SUCCESSFULLY CREATED VENDOR"));

        mockMvc.perform(post("/api/v1/vendor/vendors")
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00"))
                .andExpect(jsonPath("$.data.code").value("VND-001"));
    }

    @Test
    void createWithoutGatewayHeadersReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/vendor/vendors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("07"));
    }

    @Test
    void createWithInvalidGatewaySecretReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/vendor/vendors")
                        .header(GatewayHeaders.GATEWAY_SECRET, "wrong-secret")
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createWithBlankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/vendor/vendors")
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "VND-001",
                                  "name": " ",
                                  "email": "alpha@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("02"));
    }

    @Test
    void getAllWithoutGatewayHeadersReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/vendor/vendors"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("07"));
    }

    @Test
    void getAllWithAnyAuthenticatedRoleReturnsPagedVendors() throws Exception {
        when(vendorService.getAll(null, null, 1, 10))
                .thenReturn(GenericApiResponse.success(new PageImpl<>(List.of(vendorResponse()))));

        mockMvc.perform(get("/api/v1/vendor/vendors")
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00"))
                .andExpect(jsonPath("$.data.content[0].code").value("VND-001"));
    }

    @Test
    void updateWithNonAdminRoleReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/v1/vendor/vendors/{idf}", UUID.randomUUID())
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("06"));
    }

    @Test
    void deleteWithSuperuserRoleReturnsOk() throws Exception {
        UUID idf = UUID.randomUUID();
        when(vendorService.delete(eq(idf), eq("user-1")))
                .thenReturn(GenericApiResponse.success(null, "SUCCESSFULLY DELETED VENDOR"));

        mockMvc.perform(delete("/api/v1/vendor/vendors/{idf}", idf)
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_SUPERUSER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00"));
    }

    @Test
    void gatewaySecretIsStrippedOnErrorDispatch() throws Exception {
        assertGatewaySecretStripped(DispatcherType.ERROR);
    }

    @Test
    void gatewaySecretIsStrippedOnAsyncDispatch() throws Exception {
        assertGatewaySecretStripped(DispatcherType.ASYNC);
    }

    private void assertGatewaySecretStripped(DispatcherType dispatcherType) throws Exception {
        SecurityContextHolder.clearContext();
        GatewayHeaderAuthenticationFilter filter = new GatewayHeaderAuthenticationFilter(GATEWAY_SECRET);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setDispatcherType(dispatcherType);
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "user-1");
        request.addHeader(GatewayHeaders.USER_ROLES, "ROLE_ADMIN");
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        HttpServletRequest chained = (HttpServletRequest) filterChain.getRequest();
        assertThat(chained).isNotNull();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
    }

    private String validCreateBody() {
        return """
                {
                  "code": "VND-001",
                  "name": "PT Alpha",
                  "email": "alpha@example.com",
                  "phoneNumber": "08123456789",
                  "address": "Jl. Alpha No. 1",
                  "city": "Jakarta",
                  "country": "Indonesia"
                }
                """;
    }

    private String validUpdateBody() {
        return """
                {
                  "name": "PT Alpha Updated"
                }
                """;
    }

    private VendorResponse vendorResponse() {
        return new VendorResponse(
                UUID.randomUUID(),
                "VND-001",
                "PT Alpha",
                "alpha@example.com",
                "08123456789",
                "Jl. Alpha No. 1",
                "Jakarta",
                "Indonesia",
                "ACTIVE",
                "user-1",
                LocalDateTime.now(),
                "user-1",
                LocalDateTime.now()
        );
    }
}
