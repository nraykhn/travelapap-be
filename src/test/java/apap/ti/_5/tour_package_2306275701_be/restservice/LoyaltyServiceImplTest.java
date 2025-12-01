package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Coupon;
import apap.ti._5.tour_package_2306275701_be.model.LoyaltyPoints;
import apap.ti._5.tour_package_2306275701_be.model.PurchasedCoupon;
import apap.ti._5.tour_package_2306275701_be.repository.CouponRepository;
import apap.ti._5.tour_package_2306275701_be.repository.LoyaltyPointsRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PurchasedCouponRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.AddPointsRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.PurchaseCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UseCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtAuthenticationHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Kelas unit test untuk {LoyaltyServiceImpl}.
 */
@SpringBootTest
@DisplayName("Loyalty Service Implementation Tests")
class LoyaltyServiceImplTest {

    @Autowired
    private LoyaltyService loyaltyService;

    // --- Mock Dependencies ---
    @MockBean private CouponRepository couponRepository;
    @MockBean private LoyaltyPointsRepository pointsRepository;
    @MockBean private PurchasedCouponRepository purchasedCouponRepository;
    @MockBean private JwtAuthenticationHelper jwtAuthenticationHelper;
    @MockBean private Authentication mockAuth;

    // --- Global Data ---
    private final UUID CUST_UUID = UUID.fromString("00000000-0000-0000-0000-000000000100");
    private final String CUST_UUID_STR = CUST_UUID.toString();
    private final UUID OTHER_CUST_UUID = UUID.fromString("00000000-0000-0000-0000-000000000101");
    private final String OTHER_CUST_UUID_STR = OTHER_CUST_UUID.toString();
    private final UUID COUPON_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private Coupon mockCoupon;
    private LoyaltyPoints mockPoints;
    private PurchasedCoupon mockPurchasedCoupon;
    
    private CreateCouponRequestDTO createCouponRequest;
    private PurchaseCouponRequestDTO purchaseRequest;
    private AddPointsRequestDTO addPointsRequest;
    private UseCouponRequestDTO useCouponRequest;

    /** Helper untuk mengatur Role dan ID di Security Context */
    private void setupMockUser(String role, String userId) {
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(mockAuth);
        SecurityContextHolder.setContext(securityContext);
        
        doReturn(role).when(jwtAuthenticationHelper).getRole(any(Authentication.class));
        doReturn(userId).when(jwtAuthenticationHelper).getUserId(any(Authentication.class));
    }
    
    // Hapus setupValidUuidParsing()

    @BeforeEach
    void setUp() {
        // Setup default user (Customer, pemilik data)
        setupMockUser("Customer", CUST_UUID_STR);

        // --- Mock Entities ---
        mockCoupon = Coupon.builder().id(COUPON_ID).name("DISC 50%").points(100).percentOff(50).build();
        mockPoints = LoyaltyPoints.builder().customerId(CUST_UUID).points(200).build();
        mockPurchasedCoupon = PurchasedCoupon.builder().code("TEST-CUST-1").customerId(CUST_UUID).coupon(mockCoupon).build();

        // --- Setup DTOs ---
        createCouponRequest = new CreateCouponRequestDTO();
        createCouponRequest.setName("New Coupon");
        createCouponRequest.setPoints(50);
        createCouponRequest.setPercentOff(10);
        
        purchaseRequest = new PurchaseCouponRequestDTO();
        purchaseRequest.setCustomerId(CUST_UUID_STR);
        purchaseRequest.setCouponId(COUPON_ID);
        purchaseRequest.setCustomerName("TESTER");

        addPointsRequest = new AddPointsRequestDTO();
        addPointsRequest.setCustomerId(CUST_UUID_STR);
        addPointsRequest.setPoints(50);

        useCouponRequest = new UseCouponRequestDTO();
        useCouponRequest.setCustomerId(CUST_UUID_STR);
        useCouponRequest.setCode("VALID-CODE-1");
    }

    // ==================== GET OPERATIONS ====================

    @Test
    @DisplayName("GET All: Should retrieve all coupons")
    void testGetAllCoupons_Success() {
        doReturn(List.of(mockCoupon)).when(couponRepository).findAll();

        List<Coupon> result = loyaltyService.getAllCoupons();
        
        assertFalse(result.isEmpty());
        verify(couponRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("GET My Coupons: Should retrieve coupons for self (Customer)")
    void testGetMyCoupons_Success_Self() {
        // Mock findByCustomerId dengan CUST_UUID (hasil parsing yang diharapkan)
        doReturn(List.of(mockPurchasedCoupon)).when(purchasedCouponRepository).findByCustomerId(CUST_UUID);
        
        List<PurchasedCoupon> result = loyaltyService.getMyCoupons(CUST_UUID_STR);
        
        assertFalse(result.isEmpty());
        verify(purchasedCouponRepository, times(1)).findByCustomerId(CUST_UUID);
    }

    @Test
    @DisplayName("GET My Coupons: Should throw SecurityException for other user's coupons")
    void testGetMyCoupons_Fail_Security() {
        // User login sebagai CUST-100, mencoba akses data OTHER-CUST
        assertThrows(SecurityException.class, () -> {
            loyaltyService.getMyCoupons(OTHER_CUST_UUID_STR);
        });
        // Pastikan repository tidak dipanggil, karena validasi gagal di awal
        verify(purchasedCouponRepository, never()).findByCustomerId(any());
    }

    @Test
    @DisplayName("GET Points: Should retrieve existing points for self (Customer)")
    void testGetCustomerPoints_Success_Exists() {
        doReturn(Optional.of(mockPoints)).when(pointsRepository).findByCustomerId(CUST_UUID);
        
        LoyaltyPoints result = loyaltyService.getCustomerPoints(CUST_UUID_STR);
        
        assertEquals(200, result.getPoints());
        verify(pointsRepository, times(1)).findByCustomerId(CUST_UUID);
        verify(pointsRepository, never()).save(any(LoyaltyPoints.class));
    }

    @Test
    @DisplayName("GET Points: Should create and return 0 points if record does not exist")
    void testGetCustomerPoints_Success_NewRecord() {
        doReturn(Optional.empty()).when(pointsRepository).findByCustomerId(CUST_UUID);
        // Mock save agar mengembalikan instance yang baru dibuat
        doAnswer(invocation -> invocation.getArgument(0)).when(pointsRepository).save(any(LoyaltyPoints.class));
        
        LoyaltyPoints result = loyaltyService.getCustomerPoints(CUST_UUID_STR);
        
        assertEquals(0, result.getPoints());
        verify(pointsRepository, times(1)).findByCustomerId(CUST_UUID);
        verify(pointsRepository, times(1)).save(any(LoyaltyPoints.class));
    }

    // ==================== ADMIN OPERATIONS ====================

    @Test
    @DisplayName("CREATE Coupon: Should save new coupon definition")
    void testCreateCoupon_Success() {
        doAnswer(invocation -> invocation.getArgument(0)).when(couponRepository).save(any(Coupon.class));

        Coupon result = loyaltyService.createCoupon(createCouponRequest);
        
        assertEquals("New Coupon", result.getName());
        verify(couponRepository, times(1)).save(any(Coupon.class));
    }

    @Test
    @DisplayName("UPDATE Coupon: Should update existing coupon fields")
    void testUpdateCoupon_Success() {
        doReturn(Optional.of(mockCoupon)).when(couponRepository).findById(COUPON_ID);
        doAnswer(invocation -> invocation.getArgument(0)).when(couponRepository).save(any(Coupon.class));
        
        createCouponRequest.setName("Updated Name");
        
        Coupon result = loyaltyService.updateCoupon(COUPON_ID, createCouponRequest);
        
        assertEquals("Updated Name", result.getName());
        assertEquals(50, result.getPoints());
        verify(couponRepository, times(1)).findById(COUPON_ID);
        verify(couponRepository, times(1)).save(any(Coupon.class));
    }

    @Test
    @DisplayName("UPDATE Coupon: Should throw RuntimeException if coupon not found")
    void testUpdateCoupon_Fail_NotFound() {
        doReturn(Optional.empty()).when(couponRepository).findById(COUPON_ID);
        
        assertThrows(RuntimeException.class, () -> {
            loyaltyService.updateCoupon(COUPON_ID, createCouponRequest);
        }, "Coupon not found");
    }

    // ==================== PURCHASE OPERATIONS ====================

    @Test
    @DisplayName("PURCHASE: Should succeed if points are sufficient")
    void testPurchaseCoupon_Success() {
        // Setup: Poin Cukup (Customer memiliki 200, Kupon butuh 100)
        mockPoints.setPoints(200); 
        mockCoupon.setPoints(100);

        doReturn(Optional.of(mockCoupon)).when(couponRepository).findById(COUPON_ID);
        doReturn(Optional.of(mockPoints)).when(pointsRepository).findByCustomerId(CUST_UUID);
        doAnswer(invocation -> invocation.getArgument(0)).when(purchasedCouponRepository).save(any(PurchasedCoupon.class));

        PurchasedCoupon result = loyaltyService.purchaseCoupon(purchaseRequest);

        // Assert
        assertEquals(100, mockPoints.getPoints()); // Poin berkurang (200 - 100)
        verify(pointsRepository, times(1)).save(mockPoints);
        verify(purchasedCouponRepository, times(1)).save(any(PurchasedCoupon.class));
        assertTrue(result.getCode().matches("DISC5-TESTE-\\d+")); // Verifikasi code generation
    }

    @Test
    @DisplayName("PURCHASE Fail: Should throw IllegalStateException if points are insufficient")
    void testPurchaseCoupon_Fail_InsufficientPoints() {
        // Setup: Poin Tidak Cukup (Customer memiliki 10, Kupon butuh 100)
        mockPoints.setPoints(10); 
        mockCoupon.setPoints(100);

        doReturn(Optional.of(mockCoupon)).when(couponRepository).findById(COUPON_ID);
        doReturn(Optional.of(mockPoints)).when(pointsRepository).findByCustomerId(CUST_UUID);

        assertThrows(IllegalStateException.class, () -> {
            loyaltyService.purchaseCoupon(purchaseRequest);
        }, "Poin tidak mencukupi untuk membeli kupon ini.");
        
        verify(purchasedCouponRepository, never()).save(any());
    }

    // ==================== INTERNAL OPERATIONS ====================

    @Test
    @DisplayName("ADD Points: Should add points to existing user record")
    void testAddPoints_Success_ExistingUser() {
        doReturn(Optional.of(mockPoints)).when(pointsRepository).findByCustomerId(CUST_UUID);
        doAnswer(invocation -> invocation.getArgument(0)).when(pointsRepository).save(any(LoyaltyPoints.class));
        
        loyaltyService.addPoints(CUST_UUID_STR, 50); // Poin lama 200 + 50

        assertEquals(250, mockPoints.getPoints());
        verify(pointsRepository, times(1)).save(mockPoints);
    }
    
    @Test
    @DisplayName("ADD Points: Should create new record and add points if user not found")
    void testAddPoints_Success_NewUser() {
        doReturn(Optional.empty()).when(pointsRepository).findByCustomerId(CUST_UUID);
        
        ArgumentCaptor<LoyaltyPoints> pointsCaptor = ArgumentCaptor.forClass(LoyaltyPoints.class);
        doAnswer(invocation -> invocation.getArgument(0)).when(pointsRepository).save(pointsCaptor.capture());
        
        loyaltyService.addPoints(CUST_UUID_STR, 50);

        // Assert
        LoyaltyPoints savedPoints = pointsCaptor.getValue();
        assertEquals(50, savedPoints.getPoints()); // Poin awal 0 + 50
        assertEquals(CUST_UUID, savedPoints.getCustomerId());
        verify(pointsRepository, times(1)).save(any(LoyaltyPoints.class));
    }

    @Test
    @DisplayName("USE Coupon: Should successfully use unused coupon and return discount")
    void testUseCoupon_Success() {
        mockPurchasedCoupon.setUsedDate(null);
        mockCoupon.setPercentOff(25); // Diskon 25%
        
        doReturn(Optional.of(mockPurchasedCoupon)).when(purchasedCouponRepository).findByCodeAndCustomerId(anyString(), eq(CUST_UUID));
        doAnswer(invocation -> invocation.getArgument(0)).when(purchasedCouponRepository).save(any(PurchasedCoupon.class));

        Integer discount = loyaltyService.useCoupon(CUST_UUID_STR, "VALID-CODE-1");
        
        // Assert
        assertEquals(25, discount);
        assertNotNull(mockPurchasedCoupon.getUsedDate());
        verify(purchasedCouponRepository, times(1)).save(mockPurchasedCoupon);
    }

    @Test
    @DisplayName("USE Coupon: Should return 0 if coupon is already used")
    void testUseCoupon_Fail_AlreadyUsed() {
        mockPurchasedCoupon.setUsedDate(LocalDateTime.now());
        
        doReturn(Optional.of(mockPurchasedCoupon)).when(purchasedCouponRepository).findByCodeAndCustomerId(anyString(), eq(CUST_UUID));

        Integer discount = loyaltyService.useCoupon(CUST_UUID_STR, "USED-CODE");
        
        assertEquals(0, discount);
        verify(purchasedCouponRepository, never()).save(any());
    }

}