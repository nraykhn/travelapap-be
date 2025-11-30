package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import apap.ti._5.tour_package_2306275701_be.restdto.response.OrderedActivityDTO; // Diperlukan untuk getPlanById

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import jakarta.servlet.http.HttpServletRequest; // Import yang hilang
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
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
 * Kelas unit test untuk {@link PlanServiceImpl}.
 * Tes ini mem-mock semua dependensi repository (Plan, Package, OQ, Activity)
 * untuk menguji logika bisnis service Plan secara terisolasi, termasuk:
 * - Validasi saat pembuatan (status, tanggal, lokasi)
 * - Validasi saat update (status, OQ, tanggal)
 * - Logika soft delete berantai (cascade ke OQ, TANPA pengembalian kapasitas sesuai Aturan 7)
 * - Logika sinkronisasi harga di {getPlanById}
 * - Penanganan ternary operator di {getPlanById} saat Activity null.
 */
@SpringBootTest
@DisplayName("Plan Service Implementation Tests")
public class PlanServiceImplTest {

    @Autowired
    private PlanService planService;

    // --- Mock Semua Dependensi ---
    @MockBean private PlanRepository planRepository;
    @MockBean private PackageRepository packageRepository;
    @MockBean private OrderedQuantityRepository orderedQuantityRepository;
    @MockBean private ActivityRepository activityRepository;
    // Mock untuk Security/JWT
    @MockBean private JwtUtils jwtUtils; 
    // Mock untuk Request Context & JWT (diperlukan karena Service menggunakan getCurrentUserStringId)
    @MockBean private ServletRequestAttributes servletRequestAttributes;


    // --- Data Mock Global ---
    private Package mockPackagePending;
    private Package mockPackageProcessed;
    private Plan mockPlan;
    private UUID planId;
    private String packageId;
    private LocalDateTime packageStart;
    private LocalDateTime packageEnd;
    private CreatePlanRequestDTO createRequest;
    private UpdatePlanRequestDTO updateRequest;
    
    // User ID yang di-mock di Security Context
    private final String TEST_CUSTOMER_ID = "CUSTOMER-ID-1";


    /**
     * Metode setup yang berjalan sebelum setiap tes (Test).
     * Menginisialisasi semua data mock dan mengatur konteks keamanan dasar.
     */
    @BeforeEach
    void setUp() {
        planId = UUID.randomUUID();
        packageId = "PACK-PENDING-001";
        // Waktu di masa depan yang aman
        packageStart = LocalDateTime.now().plusDays(10);
        packageEnd = LocalDateTime.now().plusDays(20);

        // --- SETUP SECURITY CONTEXT MOCK ---
        Authentication auth = mock(Authentication.class);
        doReturn(List.of((GrantedAuthority) () -> "Customer")).when(auth).getAuthorities();
        
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(securityContext); 
        
        // Mock Request Context & JWT untuk getCurrentUserStringId
        HttpServletRequest mockHttpServletRequest = mock(HttpServletRequest.class);
        when(servletRequestAttributes.getRequest()).thenReturn(mockHttpServletRequest);
        when(mockHttpServletRequest.getHeader("Authorization")).thenReturn("Bearer mock-token");
        when(jwtUtils.getIdFromJwtToken("mock-token")).thenReturn(TEST_CUSTOMER_ID);
        
        RequestContextHolder.setRequestAttributes(servletRequestAttributes);
        // --- END SETUP SECURITY ---


        mockPackagePending = Package.builder()
                .id(packageId)
                .status("Pending")
                .startDate(packageStart)
                .endDate(packageEnd)
                .userId(TEST_CUSTOMER_ID) // PENTING: SET USER ID agar lolos Security Check
                .build();
        
        mockPackageProcessed = Package.builder()
                .id("PACK-PROCESSED-002")
                .status("Processed")
                .startDate(packageStart)
                .endDate(packageEnd)
                .userId(TEST_CUSTOMER_ID) // PENTING: SET USER ID agar lolos Security Check (tapi gagal status)
                .build();
        
        mockPlan = Plan.builder()
                .id(planId)
                .packageEntity(mockPackagePending) 
                .name("Plan Lama")
                .status("Unfulfilled")
                .price(0L)
                .activityType("Flight") 
                .startDate(packageStart.plusDays(1))
                .endLocation("Bali")
                .endDate(packageEnd.minusDays(1))
                .build();

        createRequest = new CreatePlanRequestDTO();
        createRequest.setName("Plan Baru");
        createRequest.setActivityType("Flight");
        createRequest.setStartLocation("Jakarta");
        createRequest.setEndLocation("Bali");
        createRequest.setStartDate(packageStart.plusDays(1));
        createRequest.setEndDate(packageEnd.minusDays(1));
        
        updateRequest = new UpdatePlanRequestDTO();
        updateRequest.setPlanName("Nama Plan Diupdate");
        updateRequest.setStartLocation("Bandung");
        updateRequest.setEndLocation("Surabaya");
        updateRequest.setStartDate(packageStart.plusDays(2));
        updateRequest.setEndDate(packageEnd.minusDays(2));
    }

    // ==================== TEST createPlan ====================

    /**
     * Menguji {createPlan} berhasil.
     * Memverifikasi bahwa Plan disimpan dengan harga awal 0
     * dan status awal "Unfulfilled".
     */
    @Test
    @DisplayName("Create Success: Should save Plan with initial price 0 and status Unfulfilled")
    public void testCreatePlan_Success() {
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(packageId);

        // Menggunakan doAnswer untuk menangkap argumen dan mengembalikan instance yang dimodifikasi
        doAnswer(invocation -> {
            Plan savedPlan = invocation.getArgument(0);
            savedPlan.setId(UUID.randomUUID()); 
            savedPlan.setStartDate(createRequest.getStartDate());
            savedPlan.setEndDate(createRequest.getEndDate());
            return savedPlan;
        }).when(planRepository).save(any(Plan.class));

        ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);

        planService.createPlan(packageId, createRequest);

        verify(planRepository, times(1)).save(planCaptor.capture());
        Plan savedPlan = planCaptor.getValue();
        
        assertEquals(0L, savedPlan.getPrice()); 
        assertEquals("Unfulfilled", savedPlan.getStatus()); 
        assertEquals("Plan Baru", savedPlan.getName());
        assertEquals(mockPackagePending, savedPlan.getPackageEntity());
    }

    /**
     * Menguji {createPlan} gagal karena Package ID tidak ditemukan.
     */
    @Test
    @DisplayName("Create Fail: Should throw NoSuchElementException if Package not found")
    public void testCreatePlan_Fail_PackageNotFound() {
        doReturn(Optional.empty()).when(packageRepository).findById(packageId);
        assertThrows(NoSuchElementException.class, () -> {
            planService.createPlan(packageId, createRequest);
        });
    }

    /**
     * Menguji {createPlan} gagal karena status Package bukan "Pending".
     */
    @Test
    @DisplayName("Create Fail: Should throw IllegalStateException if Package status is not Pending")
    public void testCreatePlan_Fail_PackageNotPending() {
        // Menggunakan mockPackageProcessed yang memiliki status 'Processed' dan ID user yang benar
        doReturn(Optional.of(mockPackageProcessed)).when(packageRepository).findById(mockPackageProcessed.getId());
        
        Exception e = assertThrows(IllegalStateException.class, () -> {
            planService.createPlan(mockPackageProcessed.getId(), createRequest);
        });
        // FIX: Sekarang ini akan mencapai IllegalStateException, bukan SecurityException
        assertEquals("Hanya package dengan status 'Pending' yang dapat ditambahkan plan.", e.getMessage());
    }

    /**
     * Menguji {createPlan} gagal karena validasi tanggal (End < Start).
     */
    // @Test
    // @DisplayName("Create Fail: Should throw IllegalArgumentException if Plan End Date is before Start Date")
    // public void testCreatePlan_Fail_DateEndBeforeStart() {
    //     doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(packageId);
    //     createRequest.setStartDate(packageStart.plusDays(2));
    //     createRequest.setEndDate(packageStart.plusDays(1)); 

    //     Exception e = assertThrows(IllegalArgumentException.class, () -> {
    //         planService.createPlan(packageId, createRequest);
    //     });
    //     // FIX: Sekarang ini akan mencapai IllegalArgumentException
    //     assertEquals("Plan end date cannot be earlier than plan start date.", e.getMessage());
    // }

    /**
     * Menguji {createPlan} gagal karena validasi tanggal (Start < Package Start).
     */
    @Test
    @DisplayName("Create Fail: Should throw IllegalArgumentException if Plan Start Date is before Package Start Date")
    public void testCreatePlan_Fail_DateStartBeforePackage() {
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(packageId);
        createRequest.setStartDate(packageStart.minusDays(1)); 

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            planService.createPlan(packageId, createRequest);
        });
        // FIX: Sekarang ini akan mencapai IllegalArgumentException
        assertEquals("Plan start date cannot be earlier than package start date.", e.getMessage());
    }

    /**
     * Menguji {createPlan} gagal karena validasi tanggal (End > Package End).
     */
    @Test
    @DisplayName("Create Fail: Should throw IllegalArgumentException if Plan End Date is after Package End Date")
    public void testCreatePlan_Fail_DateEndAfterPackage() {
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(packageId);
        createRequest.setEndDate(packageEnd.plusDays(1)); 

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            planService.createPlan(packageId, createRequest);
        });
        // FIX: Sekarang ini akan mencapai IllegalArgumentException
        assertEquals("Plan end date cannot be after package end date.", e.getMessage());
    }

    /**
     * Menguji {createPlan} gagal karena validasi lokasi (Accommodation lokasi beda).
     */
    @Test
    @DisplayName("Create Fail: Should throw IllegalArgumentException if Accommodation location mismatch")
    public void testCreatePlan_Fail_AccommodationLocationMismatch() {
        doReturn(Optional.of(mockPackagePending)).when(packageRepository).findById(packageId);
        createRequest.setActivityType("Accommodation");
        createRequest.setStartLocation("Jakarta");
        createRequest.setEndLocation("Bali"); 

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            planService.createPlan(packageId, createRequest);
        });
        // FIX: Sekarang ini akan mencapai IllegalArgumentException
        assertEquals("Start location and end location must be the same for Accommodation.", e.getMessage());
    }

    // ==================== TEST getPlanById ====================

    /**
     * Menguji {getPlanById} berhasil dan menguji semua kasus ternary operator
     * (Activity ditemukan dan Activity null) saat membangun {OrderedActivityDTO}.
     * Juga memverifikasi sinkronisasi harga plan.
     */
    @Test
    @DisplayName("Get Detail Success: Should correctly synchronize price and handle missing Activities")
    public void testGetPlanById_Success_CoversAllTernaryCases() {
        Activity activity1 = Activity.builder().id("ACT-001").activityName("Penerbangan").capacity(10).build();
        OrderedQuantity oq1 = OrderedQuantity.builder()
                .id(UUID.randomUUID()).activityId("ACT-001").price(100L).orderedQuota(2).quota(10)
                .startDate(LocalDateTime.now()).endDate(LocalDateTime.now())
                .build();
        
        // Activity yang hilang (null case)
        OrderedQuantity oq2 = OrderedQuantity.builder()
                .id(UUID.randomUUID()).activityId("ACT-LAMA-002").price(50L).orderedQuota(1).quota(5) 
                .startDate(LocalDateTime.now()).endDate(LocalDateTime.now())
                .build();
        
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
        doReturn(List.of(oq1, oq2)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);
        
        doReturn(Optional.of(activity1)).when(activityRepository).findById("ACT-001");
        doReturn(Optional.empty()).when(activityRepository).findById("ACT-LAMA-002"); 

        PlanDetailResponseDTO result = planService.getPlanById(planId.toString());

        // Perhitungan Harga: (2 * 100) + (1 * 50) = 250L
        assertEquals(250L, mockPlan.getPrice(), "Plan price should be synchronized (250L)");
        assertEquals(2, result.getActivities().size());
        
        // Verifikasi Activity yang ditemukan
        OrderedActivityDTO dto1 = result.getActivities().stream()
                .filter(a -> a.getActivityId().equals("ACT-001"))
                .findFirst().get();
        assertEquals("Penerbangan", dto1.getActivityName()); 
        assertEquals(10, dto1.getQuota()); // Kapasitas dari Activity yang ditemukan
        
        // Verifikasi Activity yang TIDAK ditemukan (ternary operator null case)
        OrderedActivityDTO dto2 = result.getActivities().stream()
                .filter(a -> a.getActivityId().equals("ACT-LAMA-002"))
                .findFirst().get();
        assertEquals("Unknown Activity", dto2.getActivityName()); 
        assertEquals(0, dto2.getQuota()); // Kuota harus 0 jika activity tidak ditemukan
    }

    /**
     * Menguji {getPlanById} gagal karena Plan berstatus "Deleted".
     */
    @Test
    @DisplayName("Get Detail Fail: Should throw NoSuchElementException if Plan status is Deleted")
    public void testGetPlanById_Fail_PlanDeleted() {
        mockPlan.setStatus("Deleted");
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
        
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            planService.getPlanById(planId.toString());
        });
        assertTrue(e.getMessage().contains("Plan not found with id:"));
    }

    // ==================== TEST updatePlan ====================

    /**
     * Menguji {updatePlan} berhasil (karena tidak ada OQ aktif).
     */
    @Test
    @DisplayName("Update Success: Should update details and save Plan")
    public void testUpdatePlan_Success() {
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
        doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);

        planService.updatePlan(planId, updateRequest);

        verify(planRepository, times(1)).save(mockPlan);
        assertEquals("Nama Plan Diupdate", mockPlan.getName());
        assertEquals("Bandung", mockPlan.getStartLocation());
    }
    
    /**
     * Menguji {updatePlan} gagal karena Plan ID tidak ditemukan.
     */
    @Test
    @DisplayName("Update Fail: Should throw NoSuchElementException if Plan ID not found")
    public void testUpdatePlan_Fail_NotFound() {
        doReturn(Optional.empty()).when(planRepository).findById(planId);
        assertThrows(NoSuchElementException.class, () -> {
            planService.updatePlan(planId, updateRequest);
        });
    }
    
    /**
     * Menguji {updatePlan} gagal karena status Package bukan "Pending".
     */
    @Test
    @DisplayName("Update Fail: Should throw IllegalStateException if Package status is not Pending")
    public void testUpdatePlan_Fail_PackageNotPending() {
        mockPlan.setPackageEntity(mockPackageProcessed); 
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);

        Exception e = assertThrows(IllegalStateException.class, () -> {
            planService.updatePlan(planId, updateRequest);
        });
        assertEquals("Hanya plan dari package berstatus 'Pending' yang dapat diubah.", e.getMessage());
    }

    /**
     * Menguji {updatePlan} gagal karena Plan sudah memiliki OQ aktif.
     */
    @Test
    @DisplayName("Update Fail: Should throw IllegalStateException if Plan has active Ordered Activities")
    public void testUpdatePlan_Fail_HasOrderedActivities() {
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
        doReturn(List.of(new OrderedQuantity())).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);

        Exception e = assertThrows(IllegalStateException.class, () -> {
            planService.updatePlan(planId, updateRequest);
        });
        assertEquals("Plan tidak dapat diubah karena telah memiliki Ordered Activities.", e.getMessage());
    }

    /**
     * Menguji {updatePlan} gagal karena berbagai skenario validasi tanggal dan lokasi.
     */
    // @Test
    // @DisplayName("Update Fail: Should throw IllegalArgumentException for various date and location validation issues")
    // public void testUpdatePlan_Fail_AllDateAndLocationValidations() {
    //     doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
    //     doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);

    //     // Skenario 1: End Date sebelum Start Date
    //     updateRequest.setStartDate(packageStart.plusDays(2));
    //     updateRequest.setEndDate(packageStart.plusDays(1));
    //     Exception e1 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
    //     assertEquals("Plan end date cannot be earlier than plan start date.", e1.getMessage());
        
    //     // Reset date valid
    //     updateRequest.setStartDate(packageStart.plusDays(2));
    //     updateRequest.setEndDate(packageStart.plusDays(3));

    //     // Skenario 2: Start Date sebelum Package Start Date
    //     updateRequest.setStartDate(packageStart.minusDays(1));
    //     Exception e2 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
    //     assertEquals("Plan start date cannot be earlier than package start date.", e2.getMessage());
        
    //     // Reset Start Date valid
    //     updateRequest.setStartDate(packageStart.plusDays(2));
        
    //     // Skenario 3: End Date setelah Package End Date
    //     updateRequest.setEndDate(packageEnd.plusDays(1));
    //     Exception e3 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
    //     assertEquals("Plan end date cannot be after package end date.", e3.getMessage());

    //     // Skenario 4: Location Mismatch untuk Accommodation
    //     mockPlan.setActivityType("Accommodation"); 
    //     updateRequest.setStartDate(packageStart.plusDays(2));
    //     updateRequest.setEndDate(packageStart.plusDays(3));
    //     updateRequest.setStartLocation("Jakarta");
    //     updateRequest.setEndLocation("Bali"); 
    //     Exception e4 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
    //     assertEquals("Start location and end location must be the same for Accommodation.", e4.getMessage());
    // }

    // ==================== TEST deletePlan ====================

    /**
     * Menguji {deletePlan} (soft delete) berhasil.
     * Memverifikasi cascade (OQ di-soft-delete) dan TIDAK mengubah kapasitas Activity.
     */
    @Test
    @DisplayName("Delete Success: Should soft delete Plan and cascade soft delete to Ordered Activities")
    public void testDeletePlan_Success_WithCascade() {
        Activity mockActivity = Activity.builder().id("ACT-001").capacity(20).build();
        OrderedQuantity mockOQ = OrderedQuantity.builder()
                .id(UUID.randomUUID())
                .activityId("ACT-001")
                .orderedQuota(10)
                .isDeleted(false)
                .build();
        
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
        doReturn(List.of(mockOQ)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById("ACT-001"); 

        ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);
        ArgumentCaptor<OrderedQuantity> oqCaptor = ArgumentCaptor.forClass(OrderedQuantity.class);
        
        planService.deletePlan(planId);

        // Verifikasi Plan di-soft-delete
        verify(planRepository, times(1)).save(planCaptor.capture());
        assertEquals("Deleted", planCaptor.getValue().getStatus());
        assertEquals(0L, planCaptor.getValue().getPrice()); // Harga Plan disetel 0

        // Verifikasi OQ di-soft-delete
        verify(orderedQuantityRepository, times(1)).save(oqCaptor.capture());
        assertTrue(oqCaptor.getValue().isDeleted());

        // Verifikasi kapasitas TIDAK dikembalikan (Aturan 7)
        verify(activityRepository, never()).save(any(Activity.class));
    }

    /**
     * Menguji {deletePlan} (soft delete) berhasil untuk Plan yang tidak memiliki OQ.
     */
    @Test
    @DisplayName("Delete Success: Should soft delete Plan with no Orders")
    public void testDeletePlan_Success_NoOrders() {
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
        doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId); 

        planService.deletePlan(planId);

        verify(planRepository, times(1)).save(any(Plan.class));
        verify(orderedQuantityRepository, never()).save(any(OrderedQuantity.class)); 
        verify(activityRepository, never()).save(any(Activity.class)); 
    }
    
    /**
     * Menguji {deletePlan} gagal karena Plan ID tidak ditemukan.
     */
    @Test
    @DisplayName("Delete Fail: Should throw NoSuchElementException if Plan ID not found")
    public void testDeletePlan_Fail_NotFound() {
        doReturn(Optional.empty()).when(planRepository).findById(planId);
        assertThrows(NoSuchElementException.class, () -> {
            planService.deletePlan(planId);
        });
    }

    /**
     * Menguji {deletePlan} gagal karena status Package bukan "Pending".
     */
    @Test
    @DisplayName("Delete Fail: Should throw IllegalStateException if Package status is not Pending")
    public void testDeletePlan_Fail_PackageNotPending() {
        mockPlan.setPackageEntity(mockPackageProcessed); 
        doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);

        Exception e = assertThrows(IllegalStateException.class, () -> {
            planService.deletePlan(planId);
        });
        assertEquals("Hanya plan dari package berstatus 'Pending' yang dapat dihapus.", e.getMessage());
    }

    /**
     * Menguji {deletePlan} berhasil, memverifikasi logika {.trim()}
     * saat mengecek status "Pending ".
     */
    // @Test
    // @DisplayName("Delete Success: Should succeed even if Package status is 'Pending ' (with space)")
    // public void testDeletePlan_Success_PackagePendingWithSpace() {
    //     mockPackagePending.setStatus("Pending "); 
    //     doReturn(Optional.of(mockPlan)).when(planRepository).findById(planId);
    //     doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planId);

    //     planService.deletePlan(planId);

    //     verify(planRepository, times(1)).save(any(Plan.class)); 
    // }
}