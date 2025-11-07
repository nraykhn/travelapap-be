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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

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
 * Tes ini memvalidasi logika bisnis *baru* (setelah perbaikan), termasuk:
 * - Validasi kuota "per plan" vs kuota package.
 * - TIDAK mengubah kapasitas Activity (Aturan 4 & 7).
 * - Update status "per plan" melalui helper updatePlanStatusAndPrice.
 * Semua dependensi (repository dan service lain) di-mock.
 */
@SpringBootTest
public class OrderedQuantityServiceImplTest {

    @Autowired
    private OrderedQuantityService orderedQuantityService;

    // --- Mock Semua Dependensi ---
    @MockBean private OrderedQuantityRepository orderedQuantityRepository;
    @MockBean private PlanRepository planRepository;
    @MockBean private ActivityRepository activityRepository;
    @MockBean private PlanService planService;

    // --- Data Mock Global (Lengkap untuk cegah NPE) ---
    private Package mockPackagePending;
    private Package mockPackageProcessed;
    private Plan mockPlanA; // Hanya 1 plan yang relevan untuk logika baru
    private Activity mockActivity;
    private OrderedQuantity mockOrder;
    private UUID planIdA;
    private UUID oqId;
    private String activityId;
    private String packageId;
    private CreateOrderedQuantityRequestDTO createRequest;
    private UpdateOrderedQuantityRequestDTO updateRequest;

    /**
     * Metode setup yang berjalan sebelum setiap tes (@Test).
     * Menginisialisasi semua data mock (Package, Plan, Activity, OQ, DTOs)
     * yang diperlukan untuk berbagai skenario tes.
     */
    @BeforeEach
    void setUp() {
        planIdA = UUID.randomUUID();
        oqId = UUID.randomUUID();
        activityId = "ACT-001";
        packageId = "PACK-PENDING-001";

        mockPackagePending = Package.builder()
                .id(packageId)
                .status("Pending")
                .quota(50) // Kuota package 50
                .build();

        mockPackageProcessed = Package.builder()
                .id("PACK-PROCESSED-002")
                .status("Processed")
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
    public void testCreate_Success_StatusFulfilled() {
        createRequest.setOrderedQuota(50);
        mockActivity.setCapacity(50); 
        
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity));

        // Panggilan 1 (validasi): Plan masih kosong
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA)).thenReturn(Collections.emptyList());
        
        // Panggilan 2 (helper): OQ baru (50) sudah ada
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA))
            .thenReturn(Collections.emptyList()) 
            .thenReturn(List.of(OrderedQuantity.builder().orderedQuota(50).price(100L).build())); 

        when(planService.getPlanById(planIdA.toString())).thenReturn(new PlanDetailResponseDTO());

        ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);

        // Act
        orderedQuantityService.createOrderedQuantity(createRequest);

        // Assert
        verify(planRepository, times(1)).save(planCaptor.capture()); 
        assertEquals("Fulfilled", planCaptor.getValue().getStatus());
        assertEquals(5000L, planCaptor.getValue().getPrice());
    }

    /**
     * Tes skenario SUKSES create OQ (Logika Baru).
     * Memvalidasi bahwa ketika total kuota PLAN BELUM terpenuhi (10/50),
     * status plan tetap "Unfulfilled".
     */
    @Test
    public void testCreate_Success_StatusUnfulfilled() {
        createRequest.setOrderedQuota(10); 
        
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity)); 
        
        // Panggilan 1 (validasi)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA)).thenReturn(Collections.emptyList());

        // Panggilan 2 (helper)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA))
            .thenReturn(Collections.emptyList())
            .thenReturn(List.of(OrderedQuantity.builder().orderedQuota(10).price(100L).build())); 

        when(planService.getPlanById(planIdA.toString())).thenReturn(new PlanDetailResponseDTO());

        ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);

        // Act
        orderedQuantityService.createOrderedQuantity(createRequest);

        // Assert
        verify(planRepository, times(1)).save(planCaptor.capture());
        assertEquals("Unfulfilled", planCaptor.getValue().getStatus());
    }

    /**
     * Tes skenario GAGAL create OQ karena Plan ID tidak ditemukan.
     */
    @Test
    public void testCreate_Fail_PlanNotFound() {
        when(planRepository.findById(planIdA)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertEquals("Plan not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena Activity ID tidak ditemukan.
     */
    @Test
    public void testCreate_Fail_ActivityNotFound() {
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertEquals("Activity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena status Package bukan "Pending".
     */
    @Test
    public void testCreate_Fail_PackageNotPending() {
        mockPlanA.setPackageEntity(mockPackageProcessed); 
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity));
        Exception e = assertThrows(IllegalStateException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertEquals("Hanya package dengan status 'Pending' yang dapat ditambah activity.", e.getMessage());
    }

    /**
     * Tes skenario GAGAL create OQ karena kuota yang dipesan melebihi kapasitas Activity.
     */
    @Test
    public void testCreate_Fail_ExceedActivityCapacity() {
        createRequest.setOrderedQuota(21); // Ingin 21, kapasitas activity 20
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity));
        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertTrue(e.getMessage().contains("melebihi kapasitas Activity"));
    }

    /**
     * Tes skenario GAGAL create OQ karena total kuota (baru + lama) melebihi kuota Package.
     */
    @Test
    public void testCreate_Fail_ExceedPackageQuota() {
        // Skenario: Quota package 50. Plan A sudah ada 40. Ingin tambah 11. Total 51 > 50.
        OrderedQuantity oqPlanA = OrderedQuantity.builder().orderedQuota(40).build();
        createRequest.setOrderedQuota(11); 
        
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity)); // Kapasitas 20 (cukup)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA)).thenReturn(List.of(oqPlanA)); // Plan A isi 40

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.createOrderedQuantity(createRequest);
        });
        assertTrue(e.getMessage().contains("melebihi kuota Package"));
    }

    // --- ================== ---
    // --- TES updateOrderedQuantity ---
    // --- ================== ---

    /**
     * Tes skenario SUKSES update OQ (Logika Baru).
     * Memvalidasi bahwa implementasi baru TIDAK mengubah kapasitas Activity.
     */
    @Test
    public void testUpdate_Success() {
        updateRequest.setOrderedQuota(10); // Kuota baru 10
        mockActivity.setCapacity(20); // Kapasitas Activity tetap 20
        
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder)); // OQ lama (5)
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity));
        
        // Mock validasi (total (5-5)+10 = 10)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA)).thenReturn(List.of(mockOrder));

        // Mock helper (OQ di Plan A sekarang 10)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA))
            .thenReturn(List.of(mockOrder)) // Panggilan 1 (validasi)
            .thenReturn(List.of(OrderedQuantity.builder().orderedQuota(10).price(100L).build())); // Panggilan 2 (helper)

        when(planService.getPlanById(planIdA.toString())).thenReturn(new PlanDetailResponseDTO());

        // Act
        orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);

        // Assert
        // Logika baru TIDAK mengubah kapasitas Activity
        verify(activityRepository, never()).save(any(Activity.class)); 
        verify(orderedQuantityRepository, times(1)).save(any(OrderedQuantity.class));
        verify(planRepository, times(1)).save(any(Plan.class)); 
    }

    /**
     * Tes skenario GAGAL update OQ karena OQ ID tidak ditemukan.
     */
    @Test
    public void testUpdate_Fail_OrderNotFound() {
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertEquals("Ordered Quantity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL update OQ karena OQ tersebut sudah di-soft-delete.
     */
    @Test
    public void testUpdate_Fail_OrderIsDeleted() {
        mockOrder.setDeleted(true); 
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertEquals("Ordered Quantity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL update OQ karena Plan terkait tidak ditemukan.
     */
    @Test
    public void testUpdate_Fail_PlanNotFound() {
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertEquals("Plan not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL update OQ karena Activity terkait tidak ditemukan.
     */
    @Test
    public void testUpdate_Fail_ActivityNotFound() {
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertEquals("Activity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL update OQ karena status Package bukan "Pending".
     */
    @Test
    public void testUpdate_Fail_PackageNotPending() {
        mockPlanA.setPackageEntity(mockPackageProcessed); 
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity));
        Exception e = assertThrows(IllegalStateException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        assertEquals("Hanya package dengan status 'Pending' yang dapat diubah.", e.getMessage());
    }

    /**
     * Tes skenario GAGAL update OQ karena kuota baru melebihi kapasitas Activity.
     * Diperbarui untuk mencocokkan format pesan error dari implementasi baru.
     */
    @Test
    public void testUpdate_Fail_ExceedActivityCapacity() {
        updateRequest.setOrderedQuota(30);
        mockActivity.setCapacity(15); 

        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder)); // OQ lama 5
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity));
        
        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        // Pesan error dari implementasi: "Ordered Quantity (30) melebihi sisa kapasitas Activity (15)."
        assertTrue(e.getMessage().contains("melebihi sisa kapasitas Activity"));
    }

    /**
     * Tes skenario GAGAL update OQ karena total kuota package akan terlampaui.
     * Skenario: Quota package 50. Plan A sudah punya OQ lama 5. Ingin update jadi 20.
     * Ada OQ lain di Plan A sebanyak 35. Total = (5-5) + 20 + 35 = 55 > 50. (Gagal)
     */
    @Test
    public void testUpdate_Fail_ExceedPackageQuota() {
        updateRequest.setOrderedQuota(20); // Kuota baru 20 (tidak melebihi Activity capacity 20)
        
        // Buat OQ lain di Plan A yang totalnya 35
        OrderedQuantity otherOQ = OrderedQuantity.builder()
                .id(UUID.randomUUID())
                .planId(planIdA)
                .activityId("ACT-002")
                .orderedQuota(35)
                .build();
        
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder)); // OQ lama 5
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        when(activityRepository.findById(activityId)).thenReturn(Optional.of(mockActivity)); // Capacity 20
        
        // Mock: Plan A sudah punya 2 OQ (yang lama 5 + yang lain 35 = 40)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA))
                .thenReturn(List.of(mockOrder, otherOQ));

        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            orderedQuantityService.updateOrderedQuantity(oqId, updateRequest);
        });
        // Total baru = (40 - 5) + 20 = 55 > 50 Package quota
        assertTrue(e.getMessage().contains("melebihi kuota Package"));
    }

    /**
     * Tes skenario SUKSES delete OQ (Logika Baru).
     * Memvalidasi bahwa implementasi baru TIDAK mengembalikan kapasitas Activity.
     */
    @Test
    public void testDelete_Success_ActivityFound() {
        mockActivity.setCapacity(15);
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        // Activity tidak perlu di-mock karena logika baru tidak menggunakannya
        
        // Mock helper (tidak ada OQ tersisa)
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA)).thenReturn(Collections.emptyList());
        when(planService.getPlanById(planIdA.toString())).thenReturn(new PlanDetailResponseDTO());

        // Act
        orderedQuantityService.deleteOrderedQuantity(oqId);

        // Assert
        // Logika baru TIDAK mengembalikan kapasitas Activity
        verify(activityRepository, never()).save(any(Activity.class));
        assertTrue(mockOrder.isDeleted()); 
    }

    /**
     * Tes skenario SUKSES delete OQ (Logika Baru).
     * Memvalidasi bahwa proses tetap berjalan (tidak error)
     * meskipun Activity terkait sudah tidak ada (null).
     */
    @Test
    public void testDelete_Success_ActivityNotFound() {
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));
        // Tidak perlu mock activityRepository karena logika baru tidak menggunakannya
        
        when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planIdA)).thenReturn(Collections.emptyList());
        when(planService.getPlanById(planIdA.toString())).thenReturn(new PlanDetailResponseDTO());

        // Act
        orderedQuantityService.deleteOrderedQuantity(oqId);

        // Assert
        verify(activityRepository, never()).save(any(Activity.class)); // Pastikan save tidak dipanggil
        assertTrue(mockOrder.isDeleted());
    }

    /**
     * Tes skenario GAGAL delete OQ karena OQ ID tidak ditemukan.
     */
    @Test
    public void testDelete_Fail_OrderNotFound() {
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Ordered Quantity not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL delete OQ karena OQ tersebut sudah di-soft-delete.
     */
    @Test
    public void testDelete_Fail_OrderIsDeleted() {
        mockOrder.setDeleted(true);
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Ordered Quantity not found", e.getMessage());
    }
    
    /**
     * Tes skenario GAGAL delete OQ karena Plan terkait tidak ditemukan.
     */
    @Test
    public void testDelete_Fail_PlanNotFound() {
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.empty());
        Exception e = assertThrows(NoSuchElementException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Plan not found", e.getMessage());
    }

    /**
     * Tes skenario GAGAL delete OQ karena status Package bukan "Pending".
     */
    @Test
    public void testDelete_Fail_PackageNotPending() {
        mockPlanA.setPackageEntity(mockPackageProcessed);
        when(orderedQuantityRepository.findById(oqId)).thenReturn(Optional.of(mockOrder));
        when(planRepository.findById(planIdA)).thenReturn(Optional.of(mockPlanA));

        Exception e = assertThrows(IllegalStateException.class, () -> {
            orderedQuantityService.deleteOrderedQuantity(oqId);
        });
        assertEquals("Hanya dapat menghapus dari package berstatus 'Pending'.", e.getMessage());
    }
}