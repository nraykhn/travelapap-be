package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.AddPointsRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.PurchaseCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UseCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.LoyaltyService;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class Coupon {
    public UUID id;
    public String name;
    public Integer points;
    public Integer percentOff;
    
    public Coupon(UUID id, String name) {
        this.id = id;
        this.name = name;
        this.points = 100;
        this.percentOff = 10;
    }
}

class PurchasedCoupon {
    public String code;
    public UUID purchaseId;
    public String couponName; 
    
    public PurchasedCoupon(String code, UUID purchaseId, String couponName) {
        this.code = code;
        this.purchaseId = purchaseId;
        this.couponName = couponName;
    }
}

class LoyaltyPoints {
    public String customerId;
    public Integer totalPoints;

    public LoyaltyPoints(String customerId, Integer totalPoints) {
        this.customerId = customerId;
        this.totalPoints = totalPoints;
    }
}

@WebMvcTest(controllers = LoyaltyRestController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DisplayName("Loyalty REST Controller Tests")
@TestPropertySource(properties = {"tour-package-be.app.apiKey=TEST_INTERNAL_API_KEY"})
class LoyaltyRestControllerTest {

    private static final String VALID_API_KEY = "TEST_INTERNAL_API_KEY";
    private static final String INVALID_API_KEY = "INVALID_KEY";
    private static final String CUSTOMER_ID = "CUST-001";
    private static final UUID COUPON_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LoyaltyService loyaltyService;

    @MockBean
    private JwtUtils jwtUtils;

    private PurchasedCoupon mockPurchasedCoupon;
    private Coupon mockCouponDefinition;
    private LoyaltyPoints mockLoyaltyPoints;
    
    private static final Map<String, Object> MOCK_LOYALTY_POINTS_MAP = Map.of(
        "customerId", CUSTOMER_ID,
        "totalPoints", 500
    );

    private PurchaseCouponRequestDTO purchaseRequest;
    private CreateCouponRequestDTO createCouponRequest;
    private AddPointsRequestDTO addPointsRequest;
    private UseCouponRequestDTO useCouponRequest;

    @BeforeEach
    void setUp() {
        // Mock Response instances
        mockPurchasedCoupon = new PurchasedCoupon("DISC50", UUID.randomUUID(), "Discount 10%"); 
        mockCouponDefinition = new Coupon(COUPON_ID, "Discount 10%");
        mockLoyaltyPoints = new LoyaltyPoints(CUSTOMER_ID, 500);
        
        // Setup Requests
        purchaseRequest = new PurchaseCouponRequestDTO();
        purchaseRequest.setCustomerId(CUSTOMER_ID);
        purchaseRequest.setCouponId(COUPON_ID);
        purchaseRequest.setCustomerName("Test User");

        createCouponRequest = new CreateCouponRequestDTO();
        createCouponRequest.setName("Discount 10%");
        createCouponRequest.setDescription("Test Desc");
        createCouponRequest.setPoints(100);
        createCouponRequest.setPercentOff(10);

        addPointsRequest = new AddPointsRequestDTO();
        addPointsRequest.setCustomerId(CUSTOMER_ID);
        addPointsRequest.setPoints(200);

        useCouponRequest = new UseCouponRequestDTO();
        useCouponRequest.setCustomerId(CUSTOMER_ID);
        useCouponRequest.setCode("DISC50");
    }


    @Test
    @DisplayName("GET /coupons - Should retrieve all available coupons")
    void testGetAllCoupons_Success() throws Exception {
        doReturn(List.of(mockCouponDefinition)).when(loyaltyService).getAllCoupons();

        mockMvc.perform(get("/api/loyalty/coupons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].name").value("Discount 10%"));
        
        verify(loyaltyService, times(1)).getAllCoupons();
    }

    @Test
    @DisplayName("GET /my-coupons - Should retrieve customer specific coupons")
    void testGetMyCoupons_Success() throws Exception {
        // FIX: Mengembalikan List<PurchasedCoupon>
        doReturn(List.of(mockPurchasedCoupon)).when(loyaltyService).getMyCoupons(CUSTOMER_ID);

        mockMvc.perform(get("/api/loyalty/my-coupons").param("customerId", CUSTOMER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].code").value("DISC50"));
        
        verify(loyaltyService, times(1)).getMyCoupons(CUSTOMER_ID);
    }

    @Test
    @DisplayName("POST /purchase - Should return 400 on purchase failure (e.g. Insufficient points)")
    void testPurchaseCoupon_Fail() throws Exception {
        String errorMsg = "Insufficient points to purchase coupon";
        // Menggunakan doThrow
        doThrow(new RuntimeException(errorMsg)).when(loyaltyService).purchaseCoupon(any(PurchaseCouponRequestDTO.class));

        mockMvc.perform(post("/api/loyalty/purchase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(purchaseRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
        
        verify(loyaltyService, times(1)).purchaseCoupon(any(PurchaseCouponRequestDTO.class));
    }


    @Test
    @DisplayName("POST /internal/add-points - Should add points successfully with valid API Key")
    void testAddPointsInternal_Success() throws Exception {
        // Menggunakan doNothing
        doNothing().when(loyaltyService).addPoints(CUSTOMER_ID, 200);

        mockMvc.perform(post("/api/loyalty/internal/add-points")
                        .header("X-API-KEY", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addPointsRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200));

        verify(loyaltyService, times(1)).addPoints(CUSTOMER_ID, 200);
    }

    @Test
    @DisplayName("POST /internal/add-points - Should return 403 Forbidden with invalid API Key")
    void testAddPointsInternal_InvalidKey() throws Exception {
        mockMvc.perform(post("/api/loyalty/internal/add-points")
                        .header("X-API-KEY", INVALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addPointsRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$").value("Invalid API Key"));

        verify(loyaltyService, never()).addPoints(anyString(), anyInt());
    }

    @Test
    @DisplayName("POST /internal/use-coupon - Should use coupon successfully with valid API Key")
    void testUseCouponInternal_Success() throws Exception {
        doReturn(50).when(loyaltyService).useCoupon(CUSTOMER_ID, "DISC50");

        mockMvc.perform(post("/api/loyalty/internal/use-coupon")
                        .header("X-API-KEY", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(useCouponRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(50));

        verify(loyaltyService, times(1)).useCoupon(CUSTOMER_ID, "DISC50");
    }

    @Test
    @DisplayName("POST /internal/use-coupon - Should return 403 Forbidden with invalid API Key")
    void testUseCouponInternal_InvalidKey() throws Exception {
        mockMvc.perform(post("/api/loyalty/internal/use-coupon")
                        .header("X-API-KEY", INVALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(useCouponRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$").value(0));

        verify(loyaltyService, never()).useCoupon(anyString(), anyString());
    }
}