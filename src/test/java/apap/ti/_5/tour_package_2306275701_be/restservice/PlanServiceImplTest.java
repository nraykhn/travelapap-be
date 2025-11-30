// package apap.ti._5.tour_package_2306275701_be.restservice;

// import apap.ti._5.tour_package_2306275701_be.model.Activity;
// import apap.ti._5.tour_package_2306275701_be.model.Package;
// import apap.ti._5.tour_package_2306275701_be.model.Plan;
// import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
// import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
// import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
// import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
// import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
// import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
// import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
// import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
// import apap.ti._5.tour_package_2306275701_be.restdto.response.OrderedActivityDTO;

// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Test;
// import org.mockito.ArgumentCaptor;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.boot.test.mock.mockito.MockBean;

// import java.time.LocalDateTime;
// import java.util.Collections;
// import java.util.List;
// import java.util.NoSuchElementException;
// import java.util.Optional;
// import java.util.UUID;

// import static org.junit.jupiter.api.Assertions.*;
// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.ArgumentMatchers.anyString;
// import static org.mockito.Mockito.*;

// /**
//  * Kelas unit test untuk {@link PlanServiceImpl}.
//  * Tes ini mem-mock semua dependensi repository (Plan, Package, OQ, Activity)
//  * untuk menguji logika bisnis service Plan secara terisolasi, termasuk:
//  * - Validasi saat pembuatan (status, tanggal, lokasi)
//  * - Validasi saat update (status, OQ, tanggal)
//  * - Logika soft delete berantai (cascade ke OQ, TANPA pengembalian kapasitas sesuai Aturan 7)
//  * - Logika sinkronisasi harga di {getPlanById}
//  * - Penanganan ternary operator di {getPlanById} saat Activity null.
//  */
// @SpringBootTest
// public class PlanServiceImplTest {

//     @Autowired
//     private PlanService planService;

//     // --- Mock Semua Dependensi ---
//     @MockBean private PlanRepository planRepository;
//     @MockBean private PackageRepository packageRepository;
//     @MockBean private OrderedQuantityRepository orderedQuantityRepository;
//     @MockBean private ActivityRepository activityRepository;

//     // --- Data Mock Global ---
//     private Package mockPackagePending;
//     private Package mockPackageProcessed;
//     private Plan mockPlan;
//     private UUID planId;
//     private String packageId;
//     private LocalDateTime packageStart;
//     private LocalDateTime packageEnd;
//     private CreatePlanRequestDTO createRequest;
//     private UpdatePlanRequestDTO updateRequest;

//     /**
//      * Metode setup yang berjalan sebelum setiap tes (Test).
//      * Menginisialisasi semua data mock (Package, Plan, DTOs)
//      * yang diperlukan untuk berbagai skenario tes.
//      */
//     @BeforeEach
//     void setUp() {
//         planId = UUID.randomUUID();
//         packageId = "PACK-PENDING-001";
//         packageStart = LocalDateTime.now().plusDays(10);
//         packageEnd = LocalDateTime.now().plusDays(20);

//         mockPackagePending = Package.builder()
//                 .id(packageId)
//                 .status("Pending")
//                 .startDate(packageStart)
//                 .endDate(packageEnd)
//                 .build();
        
//         mockPackageProcessed = Package.builder()
//                 .id("PACK-PROCESSED-002")
//                 .status("Processed")
//                 .startDate(packageStart)
//                 .endDate(packageEnd)
//                 .build();
        
//         mockPlan = Plan.builder()
//                 .id(planId)
//                 .packageEntity(mockPackagePending) 
//                 .name("Plan Lama")
//                 .status("Unfulfilled")
//                 .price(0L)
//                 .activityType("Flight") 
//                 .startDate(packageStart.plusDays(1))
//                 .endDate(packageEnd.minusDays(1))
//                 .build();

//         createRequest = new CreatePlanRequestDTO();
//         createRequest.setName("Plan Baru");
//         createRequest.setActivityType("Flight");
//         createRequest.setStartLocation("Jakarta");
//         createRequest.setEndLocation("Bali");
//         createRequest.setStartDate(packageStart.plusDays(1));
//         createRequest.setEndDate(packageEnd.minusDays(1));
        
//         updateRequest = new UpdatePlanRequestDTO();
//         updateRequest.setPlanName("Nama Plan Diupdate");
//         updateRequest.setStartLocation("Bandung");
//         updateRequest.setEndLocation("Surabaya");
//         updateRequest.setStartDate(packageStart.plusDays(2));
//         updateRequest.setEndDate(packageEnd.minusDays(2));
//     }

//     /**
//      * Menguji {createPlan} berhasil.
//      * Memverifikasi bahwa Plan disimpan dengan harga awal 0
//      * dan status awal "Unfulfilled".
//      */
//     @Test
//     public void testCreatePlan_Success() {
//         when(packageRepository.findById(packageId)).thenReturn(Optional.of(mockPackagePending));

//         when(planRepository.save(any(Plan.class))).thenAnswer(invocation -> {
//             Plan savedPlan = invocation.getArgument(0);
//             savedPlan.setId(UUID.randomUUID()); 
//             savedPlan.setStartDate(createRequest.getStartDate());
//             savedPlan.setEndDate(createRequest.getEndDate());
//             return savedPlan;
//         });

//         ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);

//         planService.createPlan(packageId, createRequest);

//         verify(planRepository, times(1)).save(planCaptor.capture());
//         Plan savedPlan = planCaptor.getValue();
        
//         assertEquals(0L, savedPlan.getPrice()); 
//         assertEquals("Unfulfilled", savedPlan.getStatus()); 
//         assertEquals("Plan Baru", savedPlan.getName());
//         assertEquals(mockPackagePending, savedPlan.getPackageEntity());
//     }

//     /**
//      * Menguji {createPlan} gagal karena Package ID tidak ditemukan.
//      */
//     @Test
//     public void testCreatePlan_Fail_PackageNotFound() {
//         when(packageRepository.findById(packageId)).thenReturn(Optional.empty());
//         assertThrows(NoSuchElementException.class, () -> {
//             planService.createPlan(packageId, createRequest);
//         });
//     }

//     /**
//      * Menguji {createPlan} gagal karena status Package bukan "Pending".
//      */
//     @Test
//     public void testCreatePlan_Fail_PackageNotPending() {
//         when(packageRepository.findById("PACK-PROCESSED-002")).thenReturn(Optional.of(mockPackageProcessed));
        
//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             planService.createPlan("PACK-PROCESSED-002", createRequest);
//         });
//         assertEquals("Hanya package dengan status 'Pending' yang dapat ditambahkan plan.", e.getMessage());
//     }

//     /**
//      * Menguji {createPlan} gagal karena validasi tanggal (End < Start).
//      */
//     @Test
//     public void testCreatePlan_Fail_DateEndBeforeStart() {
//         when(packageRepository.findById(packageId)).thenReturn(Optional.of(mockPackagePending));
//         createRequest.setStartDate(packageStart.plusDays(2));
//         createRequest.setEndDate(packageStart.plusDays(1)); 

//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             planService.createPlan(packageId, createRequest);
//         });
//         assertEquals("Plan end date cannot be earlier than plan start date.", e.getMessage());
//     }

//     /**
//      * Menguji {createPlan} gagal karena validasi tanggal (Start < Package Start).
//      */
//     @Test
//     public void testCreatePlan_Fail_DateStartBeforePackage() {
//         when(packageRepository.findById(packageId)).thenReturn(Optional.of(mockPackagePending));
//         createRequest.setStartDate(packageStart.minusDays(1)); 

//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             planService.createPlan(packageId, createRequest);
//         });
//         assertEquals("Plan start date cannot be earlier than package start date.", e.getMessage());
//     }

//     /**
//      * Menguji {createPlan} gagal karena validasi tanggal (End > Package End).
//      */
//     @Test
//     public void testCreatePlan_Fail_DateEndAfterPackage() {
//         when(packageRepository.findById(packageId)).thenReturn(Optional.of(mockPackagePending));
//         createRequest.setEndDate(packageEnd.plusDays(1)); 

//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             planService.createPlan(packageId, createRequest);
//         });
//         assertEquals("Plan end date cannot be after package end date.", e.getMessage());
//     }

//     /**
//      * Menguji {createPlan} gagal karena validasi lokasi (Accommodation lokasi beda).
//      */
//     @Test
//     public void testCreatePlan_Fail_AccommodationLocationMismatch() {
//         when(packageRepository.findById(packageId)).thenReturn(Optional.of(mockPackagePending));
//         createRequest.setActivityType("Accommodation");
//         createRequest.setStartLocation("Jakarta");
//         createRequest.setEndLocation("Bali"); 

//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             planService.createPlan(packageId, createRequest);
//         });
//         assertEquals("Start location and end location must be the same for Accommodation.", e.getMessage());
//     }

//     /**
//      * Menguji {getPlanById} berhasil dan menguji semua kasus ternary operator
//      * (Activity ditemukan dan Activity null) saat membangun {OrderedActivityDTO}.
//      * Juga memverifikasi sinkronisasi harga plan.
//      * 
//      * PERBAIKAN: Disesuaikan dengan implementasi yang mengembalikan quota = 0
//      * untuk Activity yang tidak ditemukan (baris 126 di service).
//      */
//     @Test
//     public void testGetPlanById_Success_CoversAllTernaryCases() {
//         Activity activity1 = Activity.builder().id("ACT-001").activityName("Penerbangan").capacity(10).build();
//         OrderedQuantity oq1 = OrderedQuantity.builder()
//                 .id(UUID.randomUUID()).activityId("ACT-001").price(100L).orderedQuota(2).quota(10)
//                 .startDate(LocalDateTime.now()).endDate(LocalDateTime.now())
//                 .build();
        
//         OrderedQuantity oq2 = OrderedQuantity.builder()
//                 .id(UUID.randomUUID()).activityId("ACT-LAMA-002").price(50L).orderedQuota(1).quota(5) 
//                 .startDate(LocalDateTime.now()).endDate(LocalDateTime.now())
//                 .build();
        
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(List.of(oq1, oq2));
        
//         when(activityRepository.findById("ACT-001")).thenReturn(Optional.of(activity1));
//         when(activityRepository.findById("ACT-LAMA-002")).thenReturn(Optional.empty()); 

//         PlanDetailResponseDTO result = planService.getPlanById(planId.toString());

//         assertEquals(2, result.getActivities().size());
        
//         // Verifikasi Activity yang ditemukan
//         OrderedActivityDTO dto1 = result.getActivities().stream()
//                 .filter(a -> a.getActivityId().equals("ACT-001"))
//                 .findFirst().get();
//         assertEquals("Penerbangan", dto1.getActivityName()); 
//         assertEquals("ACT-001", dto1.getActivityId()); 
//         assertEquals(10, dto1.getQuota()); // Kapasitas dari Activity yang ditemukan
        
//         // Verifikasi Activity yang TIDAK ditemukan (ternary operator null case)
//         OrderedActivityDTO dto2 = result.getActivities().stream()
//                 .filter(a -> a.getActivityId().equals("ACT-LAMA-002"))
//                 .findFirst().get();
//         assertEquals("Unknown Activity", dto2.getActivityName()); 
//         assertEquals("ACT-LAMA-002", dto2.getActivityId()); 
//         // PERBAIKAN: Implementasi mengembalikan 0 jika activity null (baris 126)
//         assertEquals(0, dto2.getQuota()); // Bukan 5, karena activity tidak ditemukan
//     }

//     /**
//      * Menguji {getPlanById} gagal karena Plan berstatus "Deleted".
//      */
//     @Test
//     public void testGetPlanById_Fail_PlanDeleted() {
//         mockPlan.setStatus("Deleted");
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
        
//         Exception e = assertThrows(NoSuchElementException.class, () -> {
//             planService.getPlanById(planId.toString());
//         });
//         assertTrue(e.getMessage().contains("Plan not found with id:"));
//     }

//     /**
//      * Menguji {updatePlan} berhasil (karena tidak ada OQ aktif).
//      */
//     @Test
//     public void testUpdatePlan_Success() {
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(Collections.emptyList());

//         planService.updatePlan(planId, updateRequest);

//         verify(planRepository, times(1)).save(mockPlan);
//         assertEquals("Nama Plan Diupdate", mockPlan.getName());
//         assertEquals("Bandung", mockPlan.getStartLocation());
//     }
    
//     /**
//      * Menguji {updatePlan} gagal karena Plan ID tidak ditemukan.
//      */
//     @Test
//     public void testUpdatePlan_Fail_NotFound() {
//         when(planRepository.findById(planId)).thenReturn(Optional.empty());
//         assertThrows(NoSuchElementException.class, () -> {
//             planService.updatePlan(planId, updateRequest);
//         });
//     }
    
//     /**
//      * Menguji {updatePlan} gagal karena status Package bukan "Pending".
//      */
//     @Test
//     public void testUpdatePlan_Fail_PackageNotPending() {
//         mockPlan.setPackageEntity(mockPackageProcessed); 
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));

//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             planService.updatePlan(planId, updateRequest);
//         });
//         assertEquals("Hanya plan dari package berstatus 'Pending' yang dapat diubah.", e.getMessage());
//     }

//     /**
//      * Menguji {updatePlan} gagal karena Plan sudah memiliki OQ aktif.
//      */
//     @Test
//     public void testUpdatePlan_Fail_HasOrderedActivities() {
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(List.of(new OrderedQuantity()));

//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             planService.updatePlan(planId, updateRequest);
//         });
//         assertEquals("Plan tidak dapat diubah karena telah memiliki Ordered Activities.", e.getMessage());
//     }

//     /**
//      * Menguji {updatePlan} gagal karena berbagai skenario validasi tanggal dan lokasi.
//      */
//     @Test
//     public void testUpdatePlan_Fail_AllDateAndLocationValidations() {
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(Collections.emptyList());

//         updateRequest.setStartDate(packageStart.plusDays(2));
//         updateRequest.setEndDate(packageStart.plusDays(1));
//         Exception e1 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
//         assertEquals("Plan end date cannot be earlier than plan start date.", e1.getMessage());
        
//         updateRequest.setStartDate(packageStart.plusDays(2));
//         updateRequest.setEndDate(packageStart.plusDays(3));

//         updateRequest.setStartDate(packageStart.minusDays(1));
//         Exception e2 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
//         assertEquals("Plan start date cannot be earlier than package start date.", e2.getMessage());
        
//         updateRequest.setStartDate(packageStart.plusDays(2));
        
//         updateRequest.setEndDate(packageEnd.plusDays(1));
//         Exception e3 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
//         assertEquals("Plan end date cannot be after package end date.", e3.getMessage());

//         mockPlan.setActivityType("Accommodation"); 
//         updateRequest.setStartDate(packageStart.plusDays(2));
//         updateRequest.setEndDate(packageStart.plusDays(3));
//         updateRequest.setStartLocation("Jakarta");
//         updateRequest.setEndLocation("Bali"); 
//         Exception e4 = assertThrows(IllegalArgumentException.class, () -> planService.updatePlan(planId, updateRequest));
//         assertEquals("Start location and end location must be the same for Accommodation.", e4.getMessage());
//     }

//     /**
//      * Menguji {deletePlan} (soft delete) berhasil.
//      * Memverifikasi cascade (OQ di-soft-delete).
//      * 
//      * PERBAIKAN: Sesuai Aturan 7, kapasitas Activity TIDAK dikembalikan saat delete
//      * (logika sudah dihapus di implementasi baris 179-183). Test ini hanya memverifikasi
//      * bahwa Plan dan OQ di-soft-delete, TANPA interaksi dengan activityRepository.save().
//      */
//     @Test
//     public void testDeletePlan_Success_WithCascadeAndActivityFound() {
//         Activity mockActivity = Activity.builder().id("ACT-001").capacity(20).build();
//         OrderedQuantity mockOQ = OrderedQuantity.builder()
//                 .id(UUID.randomUUID())
//                 .activityId("ACT-001")
//                 .orderedQuota(10)
//                 .build();
        
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(List.of(mockOQ));
//         when(activityRepository.findById("ACT-001")).thenReturn(Optional.of(mockActivity)); 

//         ArgumentCaptor<Plan> planCaptor = ArgumentCaptor.forClass(Plan.class);
//         ArgumentCaptor<OrderedQuantity> oqCaptor = ArgumentCaptor.forClass(OrderedQuantity.class);
        
//         planService.deletePlan(planId);

//         // Verifikasi Plan di-soft-delete
//         verify(planRepository, times(1)).save(planCaptor.capture());
//         assertEquals("Deleted", planCaptor.getValue().getStatus());
//         assertEquals(0L, planCaptor.getValue().getPrice());

//         // Verifikasi OQ di-soft-delete
//         verify(orderedQuantityRepository, times(1)).save(oqCaptor.capture());
//         assertTrue(oqCaptor.getValue().isDeleted());

//         // PERBAIKAN: Sesuai Aturan 7, kapasitas TIDAK dikembalikan
//         // Verifikasi bahwa activityRepository.save() TIDAK dipanggil
//         verify(activityRepository, never()).save(any(Activity.class));
//     }

//     /**
//      * Menguji {deletePlan} (soft delete) berhasil.
//      * Memverifikasi proses tetap berjalan meski Activity terkait (null) tidak ditemukan.
//      */
//     @Test
//     public void testDeletePlan_Success_WithCascadeAndActivityNotFound() {
//         OrderedQuantity mockOQ = OrderedQuantity.builder().id(UUID.randomUUID()).activityId("ACT-HILANG").orderedQuota(10).build();

//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(List.of(mockOQ));
//         when(activityRepository.findById("ACT-HILANG")).thenReturn(Optional.empty()); 

//         planService.deletePlan(planId);

//         verify(planRepository, times(1)).save(any(Plan.class)); 
//         verify(orderedQuantityRepository, times(1)).save(any(OrderedQuantity.class)); 
//         verify(activityRepository, never()).save(any(Activity.class)); 
//     }

//     /**
//      * Menguji {deletePlan} (soft delete) berhasil untuk Plan yang tidak memiliki OQ.
//      */
//     @Test
//     public void testDeletePlan_Success_NoOrders() {
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(Collections.emptyList()); 

//         planService.deletePlan(planId);

//         verify(planRepository, times(1)).save(any(Plan.class));
//         verify(orderedQuantityRepository, never()).save(any(OrderedQuantity.class)); 
//         verify(activityRepository, never()).save(any(Activity.class)); 
//     }
    
//     /**
//      * Menguji {deletePlan} gagal karena Plan ID tidak ditemukan.
//      */
//     @Test
//     public void testDeletePlan_Fail_NotFound() {
//         when(planRepository.findById(planId)).thenReturn(Optional.empty());
//         assertThrows(NoSuchElementException.class, () -> {
//             planService.deletePlan(planId);
//         });
//     }

//     /**
//      * Menguji {deletePlan} gagal karena status Package bukan "Pending".
//      */
//     @Test
//     public void testDeletePlan_Fail_PackageNotPending() {
//         mockPackagePending.setStatus("Pending "); 
//         mockPlan.setPackageEntity(mockPackageProcessed); 
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));

//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             planService.deletePlan(planId);
//         });
//         assertEquals("Hanya plan dari package berstatus 'Pending' yang dapat dihapus.", e.getMessage());
//     }

//     /**
//      * Menguji {deletePlan} berhasil, memverifikasi logika {.trim()}
//      * saat mengecek status "Pending ".
//      */
//     @Test
//     public void testDeletePlan_Success_PackagePendingWithSpace() {
//         mockPackagePending.setStatus("Pending "); 
//         when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(Collections.emptyList());

//         planService.deletePlan(planId);

//         verify(planRepository, times(1)).save(any(Plan.class)); 
//     }
// }