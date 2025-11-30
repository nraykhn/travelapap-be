package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils; // Diperlukan untuk mocking security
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

import jakarta.servlet.http.HttpServletRequest; // Import yang hilang
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Kelas unit test untuk {@link OrderedQuantityServiceImpl}.
 */
@SpringBootTest
@DisplayName("Ordered Quantity Service Logic Tests")
public class OrderedQuantityServiceImplTest {

    @Autowired
    private OrderedQuantityService orderedQuantityService;

    // --- Mock Semua Dependensi ---
    @MockBean private OrderedQuantityRepository orderedQuantityRepository;
    @MockBean private PlanRepository planRepository;
    @MockBean private ActivityRepository activityRepository;
    @MockBean private PlanService planService;
    // Mock untuk Security/JWT
    @MockBean private JwtUtils jwtUtils; 
    @MockBean private ServletRequestAttributes servletRequestAttributes;


    // --- Data Mock Global (Lengkap untuk cegah NPE) ---
    private Package mockPackagePending;
    private Package mockPackageProcessed;
    private Plan mockPlanA; 
    private Activity mockActivity;
    private OrderedQuantity mockOrder;
    private UUID planIdA;
    private UUID oqId;
    private String activityId;
    private String packageId;
    private CreateOrderedQuantityRequestDTO createRequest;
    private UpdateOrderedQuantityRequestDTO updateRequest;
    
    private final String TEST_CUSTOMER_ID = "CUSTOMER-ID-1";
    private final String TEST_ADMIN_ID = "ADMIN-ID-1";


    /**
     * Metode setup yang berjalan sebelum setiap tes (@Test).
     * Menginisialisasi semua data mock dan mengatur konteks keamanan dasar.
     */
    @BeforeEach
    void setUp() {
        planIdA = UUID.randomUUID();
        oqId = UUID.randomUUID();
        activityId = "ACT-001";
        packageId = "PACK-PENDING-001";
        
        // --- SETUP SECURITY CONTEXT MOCK (untuk customer valid) ---
        Authentication auth = mock(Authentication.class);
        doReturn(List.of((GrantedAuthority) () -> "Customer")).when(auth).getAuthorities();
        
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(securityContext); 
        
        // Mock Request Context & JWT untuk getCurrentUserStringId
        // FIX: Mock HttpServletRequest secara eksplisit
        HttpServletRequest mockHttpServletRequest = mock(HttpServletRequest.class);
        when(servletRequestAttributes.getRequest()).thenReturn(mockHttpServletRequest);
        when(mockHttpServletRequest.getHeader("Authorization")).thenReturn("Bearer mock-token");
        when(jwtUtils.getIdFromJwtToken("mock-token")).thenReturn(TEST_CUSTOMER_ID);
        
        RequestContextHolder.setRequestAttributes(servletRequestAttributes);
        // --- END SETUP SECURITY ---


        mockPackagePending = Package.builder()
                .id(packageId)
                .status("Pending")
                .quota(50) // Kuota package 50
                .userId(TEST_CUSTOMER_ID) // Dimiliki oleh customer yang sedang test
                .build();

        // FIX: Ubah Package Processed agar lolos Security Check (dimiliki oleh user yang sama)
        mockPackageProcessed = Package.builder()
                .id("PACK-PROCESSED-002")
                .status("Processed")
                .quota(50) 
                .userId(TEST_CUSTOMER_ID) 
                .build();
        
        mockPlanA = Plan.builder()
                .id(planIdA)
                .packageEntity(mockPackagePending) 
                .status("Unfulfilled")
                .build();
        
        mockActivity = Activity.builder()
                .id(activityId)
                .capacity(20) // Kapasitas activity 20
                .price(100L) 
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now())
                .isDeleted(false)
                .build();
        
        mockOrder = OrderedQuantity.builder()
                .id(oqId)
                .planId(planIdA)
                .activityId(activityId)
                .orderedQuota(5) // OQ lama 5
                .price(100L)
                .isDeleted(false)
                .build();

        createRequest = new CreateOrderedQuantityRequestDTO();
        createRequest.setPlanId(planIdA);
        createRequest.setActivityId(activityId);
        
        updateRequest = new UpdateOrderedQuantityRequestDTO();

        // Default mock untuk PlanService agar tidak NPE saat mengembalikan DTO
        doReturn(new PlanDetailResponseDTO()).when(planService).getPlanById(anyString());
    }


    // --- ================== ---
    // --- TES createOrderedQuantity ---
    // --- ================== ---

    /**
     * Tes skenario SUKSES create OQ (Logika Baru).
     * Memvalidasi bahwa ketika total kuota PLAN terpenuhi (50/50),
     * status PLAN tersebut di-update menjadi "Fulfilled".
     */
    @Test
    @DisplayName("Create Success: Total Quota exactly matches Package Quota (Fulfilled)")
    public void testCreate_Success_StatusFulfilled() {
        createRequest.setOrderedQuota(50);
        
        // Atur kapasitas activity minimal agar validasi lolos, namun kuota package tetap 50
        mockActivity.setCapacity(50); 
        
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);

        // Panggilan 1 (validasi): Plan masih kosong
        doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);
        
        // Panggilan 2 (helper): OQ baru (50) sudah ada (simulasi)
        // FIX: Pengecekan kuota package terjadi sebelum OQ baru disimpan, jadi existingOrders adalah List kosong.
        // Panggilan 2/helper terjadi setelah save.
        
        // FIX: Untuk menghindari konflik di updatePlanStatusAndPrice (yang terjadi setelah orderedQuantityRepository.save)
        // kita perlu memastikan setelah save, data baru tersedia.
        // Simulasi ini digunakan oleh helper updatePlanStatusAndPrice.
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA))
            .thenReturn(Collections.emptyList()) // Panggilan 1: Validasi (sebelum save)
            .thenReturn(List.of(OrderedQuantity.builder().orderedQuota(50).price(100L).build())); // Panggilan 2: Update status (setelah save)

        ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);

        // Act
        orderedQuantityService.createOrderedQuantity(createRequest);

        // Assert
        verify(planRepository, times(1)).save(planCaptor.capture()); 
        assertEquals("Fulfilled", planCaptor.getValue().getStatus());
        assertEquals(5000L, planCaptor.getValue().getPrice()); // 50 * 100L
    }

    /**
     * Tes skenario SUKSES create OQ (Logika Baru).
     * Memvalidasi bahwa ketika total kuota PLAN BELUM terpenuhi (10/50),
     * status plan tetap "Unfulfilled".
     */
    @Test
    @DisplayName("Create Success: Total Quota partially fulfilled (Unfulfilled)")
    public void testCreate_Success_StatusUnfulfilled() {
        createRequest.setOrderedQuota(10); 
        
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId); 
        
        // Panggilan 1 (validasi)
        doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);

        // Panggilan 2 (helper)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA))
            .thenReturn(Collections.emptyList()) // Panggilan 1: Validasi
            .thenReturn(List.of(OrderedQuantity.builder().orderedQuota(10).price(100L).build())); // Panggilan 2: Update status

        ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);

        // Act
        orderedQuantityService.createOrderedQuantity(createRequest);

        // Assert
        verify(planRepository, times(1)).save(planCaptor.capture());
        assertEquals("Unfulfilled", planCaptor.getValue().getStatus());
    }

    /**
     * Tes skenario GAGAL create OQ karena pengguna tidak memiliki izin (Security Check).
     */
    @Test
    @DisplayName("Create Fail: Security check fails (User ID mismatch)")
    public void testCreate_Fail_SecurityCheck() {
        // Mock Package dimiliki oleh orang lain
        mockPackagePending.setUserId("DIFFERENT-USER-ID"); 
        
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        
        // Act & Assert
        Exception e = assertThrows(SecurityException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        
        assertEquals("Anda tidak memiliki izin untuk menambahkan aktivitas ke paket ini.", e.getMessage());
        verify(orderedQuantityRepository, never()).save(any(OrderedQuantity.class));
    }

    /**
     * Tes skenario GAGAL create OQ karena Plan ID tidak ditemukan.
     */
    @Test
    @DisplayName("Create Fail: Plan not found (404)")
    public void testCreate_Fail_PlanNotFound() {
        doReturn(Optional.empty()).when(planRepository).findById(planIdA);
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertEquals("Plan not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena Activity ID tidak ditemukan.
     */
    @Test
    @DisplayName("Create Fail: Activity not found (404)")
    public void testCreate_Fail_ActivityNotFound() {
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.empty()).when(activityRepository).findById(activityId);
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertEquals("Activity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena status Package bukan "Pending".
     */
    @Test
    @DisplayName("Create Fail: Package status is Processed (400)")
    public void testCreate_Fail_PackageNotPending() {
        // Gunakan mockPackageProcessed yang memiliki TEST_CUSTOMER_ID
        mockPlanA.setPackageEntity(mockPackageProcessed); 
        
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        
        // Act & Assert
        Exception e = assertThrows(IllegalStateException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        // FIX: Sekarang tes akan mencapai IllegalStateException (bukan SecurityException)
        assertEquals("Hanya package dengan status 'Pending' yang dapat ditambah activity.", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena kuota yang dipesan melebihi kapasitas Activity.
     */
    @Test
    @DisplayName("Create Fail: Ordered Quota exceeds Activity Capacity (400)")
    public void testCreate_Fail_ExceedActivityCapacity() {
        createRequest.setOrderedQuota(21); // Ingin 21, kapasitas activity 20
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertTrue(e.getMessage().contains("melebihi kapasitas Activity"));
    }
    
    /**
     * Tes skenario GAGAL create OQ karena ordered quota <= 0.
     */
    @Test
    @DisplayName("Create Fail: Ordered Quota is zero or negative (400)")
    public void testCreate_Fail_ZeroQuota() {
        createRequest.setOrderedQuota(0); 
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertEquals("Ordered Quantity harus lebih besar dari 0.", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena total kuota (baru + lama) melebihi kuota Package.
     */
    @Test
    @DisplayName("Create Fail: Total Quota exceeds Package Quota (400)")
    public void testCreate_Fail_ExceedPackageQuota() {
        // Skenario: Quota package 50. Plan A sudah ada 40. Ingin tambah 11. Total 51 > 50.
        OrderedQuantity oqPlanA = OrderedQuantity.builder().orderedQuota(40).isDeleted(false).build();
        createRequest.setOrderedQuota(11); 
        
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        doReturn(List.of(oqPlanA)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertTrue(e.getMessage().contains("melebihi kuota Package"));
    }
    
    /**
     * Tes bahwa kapasitas Activity TIDAK diubah saat OrderedQuantity dibuat (Aturan 4).
     */
    @Test
    @DisplayName("Create: Activity capacity should NOT be decreased (Rule 4)")
    public void testCreate_ActivityCapacityNotChanged() {
        createRequest.setOrderedQuota(10); 
        
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId); 
        doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);

        orderedQuantityService.createOrderedQuantity(createRequest);

        // Assert: activityRepository.save tidak pernah dipanggil untuk Activity
        verify(activityRepository, never()).save(any(Activity.class));
        verify(orderedQuantityRepository, times(1)).save(any(OrderedQuantity.class));
    }


    // --- ================== ---
    // --- TES updateOrderedQuantity ---
    // --- ================== ---

    /**
     * Tes skenario SUKSES update OQ (Logika Baru).
     * Memvalidasi bahwa implementasi baru TIDAK mengubah kapasitas Activity (Aturan 4).
     */
    @Test
    @DisplayName("Update Success: Activity capacity should NOT be affected (Rule 4)")
    public void testUpdate_Success_CapacityNotChanged() {
        updateRequest.setOrderedQuota(10); // Kuota baru 10
        
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId); // OQ lama (5)
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        
        // Mock validasi & helper: Plan A hanya punya OQ ini (Total 10)
        doReturn(List.of(mockOrder)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);
        
        // Act
        orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);

        // Assert
        // Logika baru TIDAK mengubah kapasitas Activity
        verify(activityRepository, never()).save(any(Activity.class)); 
        verify(orderedQuantityRepository, times(1)).save(any(OrderedQuantity.class));
        verify(planRepository, times(1)).save(any(Plan.class)); 
        
        // Verifikasi OQ kuota terupdate
        ArgumentCaptor<OrderedQuantity> oqCaptor = ArgumentCaptor.forClass(OrderedQuantity.class);
        verify(orderedQuantityRepository).save(oqCaptor.capture());
        assertEquals(10, oqCaptor.getValue().getOrderedQuota());
    }
    
    /**
     * Tes skenario GAGAL update OQ karena pengguna tidak memiliki izin (Security Check).
     */
    @Test
    @DisplayName("Update Fail: Security check fails (User ID mismatch)")
    public void testUpdate_Fail_SecurityCheck() {
        // Mock Package dimiliki oleh orang lain
        mockPackagePending.setUserId("DIFFERENT-USER-ID"); 
        
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId);
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        
        // Act & Assert
        Exception e = assertThrows(SecurityException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        
        assertEquals("Anda tidak memiliki izin untuk mengubah aktivitas di paket ini.", e.getMessage());
        verify(orderedQuantityRepository, never()).save(any(OrderedQuantity.class));
    }


    /**
     * Tes skenario GAGAL update OQ karena kuota baru melebihi kapasitas Activity.
     */
    @Test
    @DisplayName("Update Fail: Ordered Quota exceeds Activity Capacity (400)")
    public void testUpdate_Fail_ExceedActivityCapacity() {
        updateRequest.setOrderedQuota(30); // Kuota baru 30
        mockActivity.setCapacity(15); // Kapasitas 15

        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId); // OQ lama 5
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        
        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertTrue(e.getMessage().contains("melebihi sisa kapasitas Activity (15)"));
    }

    /**
     * Tes skenario GAGAL update OQ karena total kuota package akan terlampaui.
     */
    @Test
    @DisplayName("Update Fail: New Total Quota exceeds Package Quota (400)")
    public void testUpdate_Fail_ExceedPackageQuota() {
        // Skenario: Quota package 50. OQ lama 5. Ingin update jadi 20. OQ lain 35. Total = 55 > 50.
        updateRequest.setOrderedQuota(20); 
        
        // Buat OQ lain di Plan A yang totalnya 35
        OrderedQuantity otherOQ = OrderedQuantity.builder()
                .id(UUID.randomUUID())
                .planId(planIdA)
                .activityId("ACT-002")
                .orderedQuota(35)
                .isDeleted(false)
                .build();
        
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId); // OQ lama 5
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(activityId);
        
        // Mock: Plan A sudah punya 2 OQ (yang lama 5 + yang lain 35 = 40)
        doReturn(List.of(mockOrder, otherOQ)).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertTrue(e.getMessage().contains("melebihi kuota Package (50)"));
    }

    // --- ================== ---
    // --- TES deleteOrderedQuantity ---
    // --- ================== ---

    /**
     * Tes skenario SUKSES delete OQ (Logika Baru).
     * Memvalidasi bahwa soft delete terjadi dan implementasi baru TIDAK mengembalikan kapasitas Activity (Aturan 7).
     */
    @Test
    @DisplayName("Delete Success: Should soft delete and not restore Activity capacity (Rule 7)")
    public void testDelete_Success() {
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId);
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        
        // Mock helper (tidak ada OQ tersisa)
        doReturn(Collections.emptyList()).when(orderedQuantityRepository).findByPlanIdAndIsDeletedFalse(planIdA);

        // Act
        orderedQuantityService.deleteOrderedQuantity(oqId);

        // Assert
        // Logika baru TIDAK mengembalikan kapasitas Activity
        verify(activityRepository, never()).save(any(Activity.class));
        
        ArgumentCaptor<OrderedQuantity> oqCaptor = ArgumentCaptor.forClass(OrderedQuantity.class);
        verify(orderedQuantityRepository, times(1)).save(oqCaptor.capture());
        assertTrue(oqCaptor.getValue().isDeleted(), "Order should be marked as deleted");
    }
    
    /**
     * Tes skenario GAGAL delete OQ karena pengguna tidak memiliki izin (Security Check).
     */
    @Test
    @DisplayName("Delete Fail: Security check fails (User ID mismatch)")
    public void testDelete_Fail_SecurityCheck() {
        // Mock Package dimiliki oleh orang lain
        mockPackagePending.setUserId("DIFFERENT-USER-ID"); 
        
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId);
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);
        
        // Act & Assert
        Exception e = assertThrows(SecurityException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        
        assertEquals("Anda tidak memiliki izin untuk menghapus aktivitas di paket ini.", e.getMessage());
        verify(orderedQuantityRepository, never()).save(any(OrderedQuantity.class));
    }


    /**
     * Tes skenario GAGAL delete OQ karena OQ ID tidak ditemukan.
     */
    @Test
    @DisplayName("Delete Fail: Ordered Quantity not found (404)")
    public void testDelete_Fail_OrderNotFound() {
        doReturn(Optional.empty()).when(orderedQuantityRepository).findById(oqId);
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Ordered Quantity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL delete OQ karena OQ tersebut sudah di-soft-delete.
     */
    @Test
    @DisplayName("Delete Fail: Ordered Quantity already deleted (404)")
    public void testDelete_Fail_OrderIsDeleted() {
        mockOrder.setDeleted(true); // Pastikan status sudah deleted di mock
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId);
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Ordered Quantity not found", e.getMessage());
    }
    
    /**
     * Tes skenario GAGAL delete OQ karena Plan terkait tidak ditemukan.
     */
    @Test
    @DisplayName("Delete Fail: Plan not found (404)")
    public void testDelete_Fail_PlanNotFound() {
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId);
        doReturn(Optional.empty()).when(planRepository).findById(planIdA);
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Plan not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL delete OQ karena status Package bukan "Pending".
     */
    @Test
    @DisplayName("Delete Fail: Package status not Pending (400)")
    public void testDelete_Fail_PackageNotPending() {
        mockPlanA.setPackageEntity(mockPackageProcessed);
        doReturn(Optional.of(mockOrder)).when(orderedQuantityRepository).findById(oqId);
        doReturn(Optional.of(mockPlanA)).when(planRepository).findById(planIdA);

        Exception e = assertThrows(IllegalStateException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Hanya dapat menghapus dari package berstatus 'Pending'.", e.getMessage());
    }
}