package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils; // Diperlukan untuk mocking
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.data.domain.Sort; // FIX: Import Sort
import org.springframework.data.domain.Sort.Direction; // FIX: Import Direction

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Kelas unit test untuk {PackageServiceImpl}.
 */
@SpringBootTest
@DisplayName("Package Service Implementation Tests")
public class PackageServiceImplTest {

    @Autowired
    private PackageService packageService;

    // --- Mock Semua Dependensi ---
    @MockBean private PackageRepository packageRepository;
    @MockBean private PlanRepository planRepository;
    @MockBean private ActivityRepository activityRepository;
    @MockBean private OrderedQuantityRepository orderedQuantityRepository;
    @MockBean private ExternalApiService externalApiService; // External Service
    @MockBean private JwtUtils jwtUtils; // JWT Helper
    @MockBean private ServletRequestAttributes servletRequestAttributes;
    
    // --- Global Data ---
    private final String CUSTOMER_ID = "CUST-100";
    private final String VENDOR_ID = "VEND-200";
    private final String ADMIN_ID = "ADMIN-300";
    private final String PACKAGE_PENDING_ID = "PACK-PENDING-001";

    private Package mockPackagePending;
    private Package mockPackageProcessed;
    private Plan mockPlanFulfilled;
    private Plan mockPlanUnfulfilled;
    private Plan mockPlanDeleted;
    private CreatePackageRequestDTO createRequest;
    private UpdatePackageRequestDTO updateRequest;

    /**
     * Helper untuk mengatur Security Context dan JWT.
     */
    private void setupMockSecurity(String role, String userId) {
        Authentication auth = mock(Authentication.class);
        doReturn(List.of((GrantedAuthority) () -> role)).when(auth).getAuthorities();
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(securityContext);

        // Mock JWT
        HttpServletRequest mockHttpServletRequest = mock(HttpServletRequest.class);
        when(servletRequestAttributes.getRequest()).thenReturn(mockHttpServletRequest);
        when(mockHttpServletRequest.getHeader("Authorization")).thenReturn("Bearer mock-token");
        // FIX: Pastikan getIdFromJwtToken mengembalikan String ID yang benar
        when(jwtUtils.getIdFromJwtToken("mock-token")).thenReturn(userId);
        RequestContextHolder.setRequestAttributes(servletRequestAttributes);
    }
    
    @BeforeEach
    void setUp() {
        // --- Inisialisasi Mock Data ---
        LocalDateTime safeStart = LocalDateTime.now().plusDays(1);
        LocalDateTime safeEnd = LocalDateTime.now().plusDays(10);
        
        mockPackagePending = Package.builder()
                .id(PACKAGE_PENDING_ID)
                .packageName("Trip Pending")
                .status("Pending")
                .price(0L) // Harga awal 0
                .quota(50) 
                .userId(CUSTOMER_ID) // Dimiliki oleh Customer
                .startDate(safeStart)
                .endDate(safeEnd)
                .build();
        
        mockPackageProcessed = Package.builder()
                .id("PACK-PROCESSED-002")
                .packageName("Trip Processed")
                .status("Waiting for Payment") // Status yang berbeda dari Pending/Deleted
                .price(100000L) 
                .quota(50)
                .userId(VENDOR_ID)
                .startDate(safeStart.minusDays(5))
                .endDate(safeEnd.minusDays(5))
                .build();

        mockPlanFulfilled = Plan.builder()
                .id(UUID.randomUUID())
                .status("Fulfilled")
                .price(30000L)
                .build();
        
        mockPlanUnfulfilled = Plan.builder()
                .id(UUID.randomUUID())
                .status("Unfulfilled")
                .price(10000L)
                .build();
        
        mockPlanDeleted = Plan.builder()
                .id(UUID.randomUUID())
                .status("Deleted")
                .price(0L)
                .build();

        // --- Setup DTOs ---
        createRequest = new CreatePackageRequestDTO();
        createRequest.setPackageName("New Package Trip");
        // FIX: Hapus setUserId karena service mengambilnya dari JWT
        // createRequest.setUserId(CUSTOMER_ID); 
        createRequest.setQuota(60);
        createRequest.setStartDate(safeStart.plusDays(1));
        createRequest.setEndDate(safeEnd.minusDays(1));
        
        updateRequest = new UpdatePackageRequestDTO();
        updateRequest.setPackageName("Updated Trip Name");
        updateRequest.setQuota(70);
        updateRequest.setStartDate(safeStart.plusDays(2));
        updateRequest.setEndDate(safeEnd.minusDays(2));
        
        // Default mock untuk External Service
        doReturn(List.of(VENDOR_ID, ADMIN_ID)).when(externalApiService).getAdminAndVendorIds();
    }

    // ==================== CREATE TESTS ====================

    @Test
    @DisplayName("Create Success: Should save new package with Price 0 and Status Pending")
    public void testCreatePackage_Success_PriceIsZero() {
        setupMockSecurity("Customer", CUSTOMER_ID); // Setup user yang membuat paket
        
        // Mock ID Generation Logic
        String todayPrefix = "PKG-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        doReturn(null).when(packageRepository).findLastIdByPrefix(todayPrefix);

        packageService.createPackage(createRequest);
        
        ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);
        verify(packageRepository, times(1)).save(packageCaptor.capture());
        Package savedPackage = packageCaptor.getValue();
        
        assertEquals(0L, savedPackage.getPrice());
        assertEquals("Pending", savedPackage.getStatus());
        assertTrue(savedPackage.getId().startsWith(todayPrefix));
        assertTrue(savedPackage.getId().endsWith("-001"));
        assertEquals(CUSTOMER_ID, savedPackage.getUserId()); // Verifikasi User ID disimpan
    }
    
    @Test
    @DisplayName("Create Success: Should generate incremental ID correctly (e.g. 007 -> 008)")
    public void testCreatePackage_Success_IncrementalID() {
        setupMockSecurity("Customer", CUSTOMER_ID);
        String todayPrefix = "PKG-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        
        // Mock last ID to be 007
        doReturn(todayPrefix + "007").when(packageRepository).findLastIdByPrefix(todayPrefix);

        packageService.createPackage(createRequest);
        
        ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);
        verify(packageRepository, times(1)).save(packageCaptor.capture());
        
        assertTrue(packageCaptor.getValue().getId().endsWith("-008"));
    }

    @Test
    @DisplayName("Create Fail: Should throw IllegalArgumentException if End date is before Start date")
    public void testCreatePackage_Fail_InvalidDate() {
        setupMockSecurity("Customer", CUSTOMER_ID);
        createRequest.setStartDate(LocalDateTime.now().plusDays(2));
        createRequest.setEndDate(LocalDateTime.now().plusDays(1));

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            packageService.createPackage(createRequest);
        });
        assertEquals("End date must be after start date", e.getMessage());
    }

    // ==================== GET ALL TESTS ====================

    @Test
    @DisplayName("GetAll: Should calculate dynamic price for Pending and filter Deleted packages")
    public void testGetAllPackages_DynamicPriceCalculation() {
        // Harga aktif Plan total: 30000 + 10000 = 40000
        mockPlanFulfilled.setPrice(30000L);
        mockPlanUnfulfilled.setPrice(10000L);
        
        mockPackagePending.setPrice(99999L); // Harga di DB (akan diabaikan)
        mockPackageProcessed.setPrice(100000L); // Harga di DB (akan dipakai)
        
        // Setup Repositories
        doReturn(List.of(mockPackagePending, mockPackageProcessed, Package.builder().status("Deleted").build()))
                .when(packageRepository).findAll(any(Sort.class)); // FIX: any(Sort.class)
        // Mock PlanRepository untuk menghitung harga Pending
        doReturn(List.of(mockPlanFulfilled, mockPlanUnfulfilled, mockPlanDeleted))
                .when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);

        setupMockSecurity("Superadmin", ADMIN_ID); // Admin lihat semua

        List<PackageResponseDTO> results = packageService.getAllPackages();

        assertEquals(2, results.size());
        
        PackageResponseDTO pendingDTO = results.stream().filter(p -> p.getId().equals(PACKAGE_PENDING_ID)).findFirst().get();
        PackageResponseDTO processedDTO = results.stream().filter(p -> p.getId().equals("PACK-PROCESSED-002")).findFirst().get();

        // Pending Price: Sum of active plans (30000 + 10000) = 40000L
        assertEquals(40000L, pendingDTO.getPrice());
        // Processed Price: Static price from DB = 100000L (harga Processed tidak dihitung ulang)
        assertEquals(100000L, processedDTO.getPrice());
    }
    
    @Test
    @DisplayName("GetAll Fail: Customer should only see own or Admin/Vendor packages")
    public void testGetAllPackages_CustomerRBAC() {
        setupMockSecurity("Customer", CUSTOMER_ID);
        
        Package pkgCustomerOwn = mockPackagePending; // User ID: CUST-100 (Own)
        Package pkgVendor = mockPackageProcessed; // User ID: VEND-200 (Trusted)
        // FIX: Pastikan ini adalah List<Plan> yangIterable
        Package pkgOtherCustomer = Package.builder().id("OTHER-CUST").status("Pending").userId("CUST-999").build(); // Untrusted
        
        doReturn(List.of(pkgCustomerOwn, pkgVendor, pkgOtherCustomer))
                .when(packageRepository).findAll(any(Sort.class)); // FIX: any(Sort.class)
        
        List<PackageResponseDTO> results = packageService.getAllPackages();
        
        // Expected: CUST-100 (own) dan VEND-200 (trusted)
        assertEquals(2, results.size());
        assertTrue(results.stream().anyMatch(p -> p.getId().equals(PACKAGE_PENDING_ID)));
        assertTrue(results.stream().anyMatch(p -> p.getId().equals("PACK-PROCESSED-002")));
        assertFalse(results.stream().anyMatch(p -> p.getId().equals("OTHER-CUST")));
    }


    // ==================== GET DETAIL TESTS ====================

    // @Test
    // @DisplayName("Get Detail Success: Should return detail and sync dynamic price for Pending")
    // public void testGetDetailById_Success_Pending() {
    //     setupMockSecurity("Tour Package Vendor", VENDOR_ID);
    //     mockPackagePending.setPrice(99999L);
        
    //     doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
    //     doReturn(List.of(mockPlanFulfilled, mockPlanUnfulfilled)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
        
    //     // Harga total aktif: 30000 + 10000 = 40000
    //     mockPlanFulfilled.setPrice(30000L);
    //     mockPlanUnfulfilled.setPrice(10000L);

    //     PackageDetailResponseDTO result = packageService.getDetailById(PACKAGE_PENDING_ID);

    //     assertEquals(40000L, result.getPrice()); // Harga dihitung ulang
    //     assertEquals(2, result.getPlans().size());
    // }
    
    @Test
    @DisplayName("Get Detail Success: Customer sees own package details")
    public void testGetDetailById_CustomerOwn() {
        setupMockSecurity("Customer", CUSTOMER_ID);
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        doReturn(Collections.emptyList()).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
        
        assertDoesNotThrow(() -> packageService.getDetailById(PACKAGE_PENDING_ID));
    }
    
    @Test
    @DisplayName("Get Detail Fail: Customer cannot see Admin/Vendor's Plans (RBAC Filter Plans)")
    public void testGetDetailById_CustomerFilteredPlans() {
        setupMockSecurity("Customer", CUSTOMER_ID);
        
        // Atur agar package ini BUKAN milik customer yang login, tapi milik VENDOR
        mockPackagePending.setUserId(VENDOR_ID);
        
        // Set Plan milik customer agar kita bisa cek filtering
        Plan customerPlan = Plan.builder().status("Fulfilled").price(100L).build();
        customerPlan.setPackageEntity(mockPackagePending);

        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        // Plans: 1 Fulfilled, 1 Deleted, 1 Unfulfilled
        doReturn(List.of(mockPlanFulfilled, mockPlanDeleted, mockPlanUnfulfilled))
            .when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
        
        PackageDetailResponseDTO result = packageService.getDetailById(PACKAGE_PENDING_ID);

        // Expected: Customer hanya boleh lihat package detail, tapi List Plans HARUS KOSONG 
        // karena package ini bukan milik Customer yang login.
        assertTrue(result.getPlans().isEmpty());
        
        // Verifikasi harga dihitung dari 0 karena tidak ada plan yang visible
        assertEquals(0L, result.getPrice()); 
    }


    // ==================== UPDATE TESTS ====================

    @Test
    @DisplayName("Update Success: Should update metadata if no active plans exist")
    public void testUpdatePackage_Success_NoActivePlans() {
        setupMockSecurity("Tour Package Vendor", VENDOR_ID);
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        
        // Mock: Hanya ada plan deleted
        doReturn(List.of(mockPlanDeleted)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
        
        packageService.updatePackage(PACKAGE_PENDING_ID, updateRequest);

        verify(packageRepository, times(1)).save(mockPackagePending);
        assertEquals("Updated Trip Name", mockPackagePending.getPackageName());
        assertEquals(70, mockPackagePending.getQuota());
    }

    @Test
    @DisplayName("Update Fail: Should throw IllegalStateException if active plans exist")
    public void testUpdatePackage_Fail_HasActivePlans() {
        setupMockSecurity("Tour Package Vendor", VENDOR_ID);
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        
        // Mock: Ada plan aktif (Fulfilled)
        doReturn(List.of(mockPlanFulfilled)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);

        Exception e = assertThrows(IllegalStateException.class, () -> {
            packageService.updatePackage(PACKAGE_PENDING_ID, updateRequest);
        });
        assertEquals("Package tidak dapat diubah karena telah memiliki plan.", e.getMessage());
    }
    
    @Test
    @DisplayName("Update Fail: Should throw SecurityException if user is not owner/trusted (Customer cannot update other customer's package)")
    public void testUpdatePackage_Fail_CustomerRBAC() {
        setupMockSecurity("Customer", "CUST-OTHER"); // User lain
        mockPackagePending.setUserId(CUSTOMER_ID); // Package milik CUST-100
        
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        doReturn(List.of(mockPlanDeleted)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);

        Exception e = assertThrows(SecurityException.class, () -> {
            packageService.updatePackage(PACKAGE_PENDING_ID, updateRequest);
        });
        assertEquals("Anda hanya dapat mengupdate package buatan sendiri.", e.getMessage());
    }
    
    
    // ==================== DELETE TESTS ====================

    @Test
    @DisplayName("Delete Success: Should soft delete Package, Plans, and Orders (Cascade)")
    public void testDeletePackage_Success_Cascade() {
        setupMockSecurity("Tour Package Vendor", VENDOR_ID);
        
        UUID planId = mockPlanFulfilled.getId();
        OrderedQuantity mockOrder = OrderedQuantity.builder().id(UUID.randomUUID()).planId(planId).orderedQuota(5).build();

        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        doReturn(List.of(mockPlanFulfilled)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
        doReturn(List.of(mockOrder)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);
        
        packageService.deletePackage(PACKAGE_PENDING_ID);

        // 1. Verifikasi Package di-soft-delete
        verify(packageRepository, times(1)).save(mockPackagePending);
        assertEquals("Deleted", mockPackagePending.getStatus());
        
        // 2. Verifikasi Plan di-soft-delete (set status="Deleted", price=0L)
        verify(planRepository, times(1)).saveAll(argThat(list -> ((List<Plan>) list).size() == 1 && ((Plan)((List<Plan>) list).get(0)).getStatus().equals("Deleted"))); // FIX: Menggunakan cast List<Plan>
        
        // 3. Verifikasi OrderedQuantity di-soft-delete
        verify(orderedQuantityRepository, times(1)).save(argThat(order -> order.isDeleted()));
        
        // 4. Verifikasi tidak ada interaksi Activity (sesuai Aturan 7)
        verify(activityRepository, never()).findById(anyString());
    }

    @Test
    @DisplayName("Delete Fail: Should throw IllegalStateException if Package status is not Pending")
    public void testDeletePackage_Fail_NotPending() {
        setupMockSecurity("Tour Package Vendor", VENDOR_ID);
        doReturn(Optional.of(mockPackageProcessed)).when(packageRepository).findById("PACK-PROCESSED-002");
        
        Exception e = assertThrows(IllegalStateException.class, () -> {
            packageService.deletePackage("PACK-PROCESSED-002");
        });
        assertEquals("Hanya package dengan status 'Pending' yang dapat dihapus.", e.getMessage());
    }
    
    // ==================== PROCESS TESTS ====================

    @Test
    @DisplayName("Process Success: Should set status 'Waiting for Payment', save price, and call External Bill Service")
    public void testProcessPackage_Success_FinalizeCapacity() throws Exception {
        setupMockSecurity("Customer", CUSTOMER_ID);

        // Setup: Package Pending, Plans Fulfilled
        mockPackagePending.setPrice(999L);
        mockPlanFulfilled.setPrice(50000L); // Final price 50000L
        mockPlanFulfilled.setStatus("Fulfilled");
        
        // Order: OQ 10, Activity Capacity 20
        OrderedQuantity mockOrder = OrderedQuantity.builder().id(UUID.randomUUID()).activityId("ACT-KUOTA").orderedQuota(10).build();
        Activity mockActivity = Activity.builder().id("ACT-KUOTA").activityName("Tiket").capacity(20).build();

        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
        doReturn(List.of(mockPlanFulfilled)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
        doReturn(List.of(mockOrder)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(mockPlanFulfilled.getId());
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById("ACT-KUOTA");
        
        // Mock save activity (untuk pengurangan kapasitas)
        doReturn(mockActivity).when(activityRepository).save(any(Activity.class));
        
        // Mock Bill Service Success
        doNothing().when(externalApiService).createBill(anyString(), anyString(), anyLong(), anyString());

        packageService.processPackage(PACKAGE_PENDING_ID);

        // 1. Verifikasi Status dan Harga Package
        ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);
        verify(packageRepository, times(1)).save(packageCaptor.capture());
        assertEquals("Waiting for Payment", packageCaptor.getValue().getStatus());
        assertEquals(50000L, packageCaptor.getValue().getPrice());

        // 2. Verifikasi Kapasitas Activity Dikurangi (20 - 10 = 10)
        verify(activityRepository, times(1)).save(argThat(a -> a.getCapacity() == 10));

        // 3. Verifikasi External Bill Service Dipanggil
        verify(externalApiService, times(1)).createBill(eq(CUSTOMER_ID), eq(PACKAGE_PENDING_ID), eq(50000L), anyString());
    }

    // @Test
    // @DisplayName("Process Fail: Should throw IllegalStateException if Activity Capacity Insufficient (Concurrency Check)")
    // public void testProcessPackage_Fail_InsufficientCapacity() {
    //     setupMockSecurity("Customer", CUSTOMER_ID);

    //     mockPlanFulfilled.setStatus("Fulfilled");
    //     OrderedQuantity mockOrder = OrderedQuantity.builder().id(UUID.randomUUID()).activityId("ACT-KUOTA").orderedQuota(15).build(); // Butuh 15
    //     Activity mockActivity = Activity.builder().id("ACT-KUOTA").capacity(10).build(); // Tersedia 10

    //     doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(PACKAGE_PENDING_ID);
    //     doReturn(List.of(mockPlanFulfilled)).when(planRepository).findByPackageEntityId(PACKAGE_PENDING_ID);
    //     doReturn(List.of(mockOrder)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(mockPlanFulfilled.getId());
    //     doReturn(Optional.of(mockActivity)).when(activityRepository).findById("ACT-KUOTA");

    //     Exception e = assertThrows(IllegalStateException.class, () -> {
    //         packageService.processPackage(PACKAGE_PENDING_ID);
    //     });

    //     // Verifikasi error karena 10 < 15
    //     assertTrue(e.getMessage().contains("Gagal memproses: Kapasitas untuk aktivitas 'Tiket' tidak mencukupi. Tersisa: 10, Dibutuhkan: 15"));
        
    //     // Verifikasi tidak ada save yang terjadi (Rollback oleh @Transactional)
    //     verify(packageRepository, never()).save(any(Package.class));
    //     verify(activityRepository, never()).save(any(Activity.class));
    // }
}