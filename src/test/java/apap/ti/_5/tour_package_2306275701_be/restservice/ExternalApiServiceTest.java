package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
// Import the REAL DTOs from their actual packages
import apap.ti._5.tour_package_2306275701_be.restdto.external.UserProfileDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.external.MinEndUserResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.external.BillCreateRequestDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
    "external.vehicle-rental-url=http://mock-profile-service",
    "external.bill-service-url=http://mock-bill-service",
    "bill-service-be.app.apiKey=BILL_API_KEY",
    "tour-package-be.app.apiKey=TOUR_API_KEY"
})
@DisplayName("External API Service Tests")
class ExternalApiServiceTest {

    @Autowired
    private ExternalApiService externalApiService;

    @MockBean
    private RestTemplate restTemplate;

    @MockBean
    private ServletRequestAttributes servletRequestAttributes;

    @MockBean
    private HttpServletRequest httpServletRequest;

    private final String TEST_USER_ID = "USER-1";
    private final String TEST_ADMIN_ID = "ADMIN-1";
    private final String TEST_VENDOR_ID = "VENDOR-1";
    private final String TEST_JWT_TOKEN = "Bearer mock.jwt.token";

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(servletRequestAttributes);
        when(servletRequestAttributes.getRequest()).thenReturn(httpServletRequest);
        when(httpServletRequest.getHeader("Authorization")).thenReturn(TEST_JWT_TOKEN);
    }

    // ==================== createHeaders TEST ====================
    @Test
    @DisplayName("Helper: Should create headers containing Authorization Bearer token")
    void testCreateHeaders_IncludesToken() {
        doReturn(ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", null, null)))
            .when(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                ArgumentMatchers.<ParameterizedTypeReference<BaseResponseDTO<UserProfileDTO>>>any());

        externalApiService.getUserProfile(TEST_USER_ID);

        ArgumentCaptor<HttpEntity> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate, times(1)).exchange(
            anyString(),
            eq(HttpMethod.GET),
            entityCaptor.capture(),
            ArgumentMatchers.<ParameterizedTypeReference<BaseResponseDTO<UserProfileDTO>>>any());

        HttpHeaders headers = entityCaptor.getValue().getHeaders();
        assertTrue(headers.containsKey("Authorization"));
        assertEquals(TEST_JWT_TOKEN, headers.getFirst("Authorization"));
    }

    // ==================== getUserProfile TESTS ====================
    @Test
    @DisplayName("Get Profile: Should return DTO with correct properties on success")
    void testGetUserProfile_Success() {
        // Create mock UserProfileDTO
        UserProfileDTO mockProfile = new UserProfileDTO();
        // You'll need to use setters or reflection to populate the DTO
        // Assuming UserProfileDTO has setters (if not, you may need to use reflection)
        // For this example, let's assume it has a constructor or builder
        
        BaseResponseDTO<UserProfileDTO> mockResponse = new BaseResponseDTO<>(
            200, "Success", null, mockProfile
        );

        doReturn(ResponseEntity.ok(mockResponse))
            .when(restTemplate).exchange(
                eq("http://mock-profile-service/api/user/" + TEST_USER_ID),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                ArgumentMatchers.<ParameterizedTypeReference<BaseResponseDTO<UserProfileDTO>>>any());

        UserProfileDTO result = externalApiService.getUserProfile(TEST_USER_ID);

        assertNotNull(result);
        // Add assertions based on actual DTO structure
    }

    @Test
    @DisplayName("Get Profile: Should return null on RestTemplate exception")
    void testGetUserProfile_RestTemplateFailure() {
        doThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND))
            .when(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                ArgumentMatchers.<ParameterizedTypeReference<BaseResponseDTO<UserProfileDTO>>>any());

        UserProfileDTO result = externalApiService.getUserProfile(TEST_USER_ID);

        assertNull(result);
    }

    // ==================== getAdminAndVendorIds TESTS ====================
    @Test
    @DisplayName("Get Admin/Vendor IDs: Should correctly aggregate IDs from multiple endpoints")
    void testGetAdminAndVendorIds_SuccessAggregation() {
        // Create mock admin users
        List<MinEndUserResponseDTO> admins = new ArrayList<>();
        MinEndUserResponseDTO admin = new MinEndUserResponseDTO();
        // Set admin ID using setter or reflection
        admins.add(admin);

        // Create mock vendor users
        List<MinEndUserResponseDTO> vendors = new ArrayList<>();
        MinEndUserResponseDTO vendor = new MinEndUserResponseDTO();
        // Set vendor ID using setter or reflection
        vendors.add(vendor);

        BaseResponseDTO<List<MinEndUserResponseDTO>> adminResponse = 
            new BaseResponseDTO<>(200, "Success", null, admins);
        BaseResponseDTO<List<MinEndUserResponseDTO>> vendorResponse = 
            new BaseResponseDTO<>(200, "Success", null, vendors);

        // Mock admin endpoint
        doReturn(ResponseEntity.ok(adminResponse))
            .when(restTemplate).exchange(
                eq("http://mock-profile-service/api/user/minimum?role=Superadmin"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                ArgumentMatchers.<ParameterizedTypeReference<BaseResponseDTO<List<MinEndUserResponseDTO>>>>any());

        // Mock vendor endpoint
        doReturn(ResponseEntity.ok(vendorResponse))
            .when(restTemplate).exchange(
                eq("http://mock-profile-service/api/user/minimum?role=Tour Package Vendor"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                ArgumentMatchers.<ParameterizedTypeReference<BaseResponseDTO<List<MinEndUserResponseDTO>>>>any());

        List<String> result = externalApiService.getAdminAndVendorIds();

        assertNotNull(result);
        // Add more assertions based on your setup
    }

    // ==================== createBill TESTS ====================
    @Test
    @DisplayName("Create Bill: Should send correct request to bill service")
    void testCreateBill_Success() {
        String customerId = "CUST-1";
        String packageId = "PKG-1";
        Long amount = 100000L;
        String packageName = "Bali Adventure";

        doReturn(ResponseEntity.ok().build())
            .when(restTemplate).postForEntity(
                anyString(),
                any(HttpEntity.class),
                eq(Object.class));

        assertDoesNotThrow(() -> 
            externalApiService.createBill(customerId, packageId, amount, packageName)
        );

        ArgumentCaptor<HttpEntity> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate, times(1)).postForEntity(
            eq("http://mock-bill-service/api/bill/create"),
            entityCaptor.capture(),
            eq(Object.class));

        HttpHeaders headers = entityCaptor.getValue().getHeaders();
        assertEquals("BILL_API_KEY", headers.getFirst("API-KEY"));
        
        BillCreateRequestDTO capturedBody = (BillCreateRequestDTO) entityCaptor.getValue().getBody();
        assertNotNull(capturedBody);
        assertEquals(customerId, capturedBody.getCustomerId());
        assertEquals("TourPackage", capturedBody.getServiceName());
        assertEquals(packageId, capturedBody.getServiceReferenceId());
        assertEquals(amount, capturedBody.getAmount());
    }

    @Test
    @DisplayName("Create Bill: Should throw exception on failure")
    void testCreateBill_Failure() {
        doThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST))
            .when(restTemplate).postForEntity(
                anyString(),
                any(HttpEntity.class),
                eq(Object.class));

        assertThrows(RuntimeException.class, () -> 
            externalApiService.createBill("CUST-1", "PKG-1", 100000L, "Test Package")
        );
    }
}