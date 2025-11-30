// package apap.ti._5.tour_package_2306275701_be.restservice;

// import apap.ti._5.tour_package_2306275701_be.model.Activity;
// import apap.ti._5.tour_package_2306275701_be.model.Package;
// import apap.ti._5.tour_package_2306275701_be.model.Plan;
// import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
// import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
// import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
// import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
// import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
// import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
// import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
// import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
// import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;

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
// import static org.mockito.Mockito.*;

// /**
//  * Kelas unit test untuk {PackageServiceImpl}.
//  * Tes ini mem-mock semua dependensi repository (Package, Plan, Activity, OQ)
//  * untuk menguji logika bisnis service, terutama:
//  * - Logika harga (Pending vs Processed)
//  * - Pembuatan ID kustom
//  * - Validasi status
//  * - Logika soft delete berantai (cascade)
//  * - Logika pemrosesan package
//  */
// @SpringBootTest
// public class PackageServiceImplTest {

//     @Autowired
//     private PackageService packageService;

//     // Mock semua dependensi repository
//     @MockBean private PackageRepository packageRepository;
//     @MockBean private PlanRepository planRepository;
//     @MockBean private ActivityRepository activityRepository;
//     @MockBean private OrderedQuantityRepository orderedQuantityRepository;

//     // --- Data Mock Global ---
//     private Package mockPackagePending;
//     private Package mockPackageProcessed;
//     private Plan mockPlanActive;
//     private Plan mockPlanDeleted;
    
//     /**
//      * Metode setup yang berjalan sebelum setiap tes (Test).
//      * Menginisialisasi data mock umum (Package, Plan) untuk digunakan
//      * dalam berbagai skenario tes.
//      */
//     @BeforeEach
//     void setUp() {
//         mockPackagePending = Package.builder()
//                 .id("PACK-PENDING-001")
//                 .status("Pending")
//                 .price(0L) 
//                 .quota(100)
//                 .startDate(LocalDateTime.now().plusDays(1))
//                 .endDate(LocalDateTime.now().plusDays(10))
//                 .build();
        
//         mockPackageProcessed = Package.builder()
//                 .id("PACK-PROCESSED-002")
//                 .status("Processed")
//                 .price(50000L) 
//                 .quota(50)
//                 .startDate(LocalDateTime.now().minusDays(5))
//                 .endDate(LocalDateTime.now().minusDays(1))
//                 .build();

//         mockPlanActive = Plan.builder()
//                 .id(UUID.randomUUID())
//                 .name("Plan Aktif")
//                 .status("Unfulfilled")
//                 .price(10000L)
//                 .activityType("Flight")
//                 .startDate(LocalDateTime.now().plusDays(2))
//                 .endDate(LocalDateTime.now().plusDays(3))
//                 .startLocation("Jakarta")
//                 .endLocation("Bali")
//                 .build();
        
//         mockPlanDeleted = Plan.builder()
//                 .id(UUID.randomUUID())
//                 .name("Plan Dihapus")
//                 .status("Deleted")
//                 .price(99999L) 
//                 .activityType("Hotel")
//                 .startDate(LocalDateTime.now().plusDays(4))
//                 .endDate(LocalDateTime.now().plusDays(5))
//                 .startLocation("Bali")
//                 .endLocation("Bali")
//                 .build();
//     }

//     /**
//      * Menguji {createPackage} berhasil.
//      * Memverifikasi bahwa harga awal di-set ke 0, status "Pending",
//      * dan ID-nya menggunakan format "-001" untuk user pertama.
//      */
//     @Test
//     public void testCreatePackage_Success_PriceIsZero() {
//         CreatePackageRequestDTO request = new CreatePackageRequestDTO();
//         request.setUserId("user-123");
//         request.setStartDate(LocalDateTime.now());
//         request.setEndDate(LocalDateTime.now().plusDays(1));

//         when(packageRepository.findLastIdByUserId("user-123")).thenReturn(null);
        
//         ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);

//         packageService.createPackage(request);
        
//         verify(packageRepository, times(1)).save(packageCaptor.capture());
//         Package savedPackage = packageCaptor.getValue();
        
//         assertEquals(0L, savedPackage.getPrice()); 
//         assertEquals("Pending", savedPackage.getStatus());
//         assertTrue(savedPackage.getId().endsWith("-001"));
//     }
    
//     /**
//      * Menguji {getAllPackages}.
//      * Memverifikasi bahwa package berstatus "Deleted" difilter
//      * dan harga dinamis dihitung untuk status "Pending" (dari total plan aktif),
//      * sementara harga statis digunakan untuk "Processed".
//      */
//     @Test
//     public void testGetAllPackages_FiltersDeletedAndCalculatesDynamicPrice() {
//         mockPlanActive.setPrice(100L); 
//         when(planRepository.findByPackageEntityId(mockPackagePending.getId()))
//                 .thenReturn(List.of(mockPlanActive, mockPlanDeleted));
        
//         when(packageRepository.findAll()).thenReturn(List.of(
//                 mockPackagePending, 
//                 mockPackageProcessed, 
//                 Package.builder().id("PACK-DELETED-003").status("Deleted").build()
//         ));

//         List<PackageResponseDTO> results = packageService.getAllPackages();

//         assertEquals(2, results.size()); 
        
//         PackageResponseDTO pendingDTO = results.stream().filter(p -> p.getId().equals("PACK-PENDING-001")).findFirst().get();
//         PackageResponseDTO processedDTO = results.stream().filter(p -> p.getId().equals("PACK-PROCESSED-002")).findFirst().get();

//         assertEquals(100L, pendingDTO.getPrice()); 
//         assertEquals(50000L, processedDTO.getPrice()); 
//     }

//     /**
//      * Menguji {getDetailById} untuk package "Pending".
//      * Memverifikasi harga yang dikembalikan adalah harga dinamis (total plan aktif).
//      */
//     @Test
//     public void testGetDetailById_Success_PendingDynamicPrice() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001"))
//                 .thenReturn(List.of(mockPlanActive, mockPlanDeleted)); 

//         PackageDetailResponseDTO result = packageService.getDetailById("PACK-PENDING-001");

//         assertNotNull(result);
//         assertEquals(10000L, result.getPrice()); 
//         assertEquals("Pending", result.getStatus());
//     }

//     /**
//      * Menguji {getDetailById} untuk package "Processed".
//      * Memverifikasi harga yang dikembalikan adalah harga statis (final) dari DB.
//      */
//     @Test
//     public void testGetDetailById_Success_ProcessedStaticPrice() {
//         when(packageRepository.findById("PACK-PROCESSED-002")).thenReturn(Optional.of(mockPackageProcessed));
//         when(planRepository.findByPackageEntityId("PACK-PROCESSED-002"))
//                 .thenReturn(List.of(mockPlanActive));

//         PackageDetailResponseDTO result = packageService.getDetailById("PACK-PROCESSED-002");

//         assertNotNull(result);
//         assertEquals(50000L, result.getPrice()); 
//         assertEquals("Processed", result.getStatus());
//     }

//     /**
//      * Menguji {getDetailById} untuk package dengan tanggal null.
//      * Memverifikasi service tidak melempar NullPointerException.
//      */
//     @Test
//     public void testGetDetailById_Success_WithNullDates() {
//         mockPackagePending.setStartDate(null);
//         mockPackagePending.setEndDate(null);
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(Collections.emptyList());

//         PackageDetailResponseDTO result = packageService.getDetailById("PACK-PENDING-001");

//         assertNotNull(result);
//         assertNull(result.getStartDate()); 
//         assertNull(result.getEndDate()); 
//     }

//     /**
//      * Menguji {getDetailById} gagal karena ID tidak ditemukan.
//      */
//     @Test
//     public void testGetDetailById_Fail_NotFound() {
//         when(packageRepository.findById("ID-SALAH")).thenReturn(Optional.empty());
        
//         Exception e = assertThrows(RuntimeException.class, () -> {
//             packageService.getDetailById("ID-SALAH");
//         });
//         assertEquals("Package not found", e.getMessage());
//     }
    
//     /**
//      * Menguji {getDetailById} gagal karena package berstatus "Deleted".
//      */
//     @Test
//     public void testGetDetailById_Fail_IsDeleted() {
//         Package deletedPkg = Package.builder().id("PACK-DELETED-003").status("Deleted").build();
//         when(packageRepository.findById("PACK-DELETED-003")).thenReturn(Optional.of(deletedPkg));

//         Exception e = assertThrows(RuntimeException.class, () -> {
//             packageService.getDetailById("PACK-DELETED-003");
//         });
//         assertEquals("Package not found", e.getMessage()); 
//     }

//     /**
//      * Menguji {createPackage} untuk user baru (ID pertama).
//      * Memverifikasi ID diakhiri dengan "-001".
//      */
//     @Test
//     public void testCreatePackage_Success_FirstPackage() {
//         CreatePackageRequestDTO request = new CreatePackageRequestDTO();
//         request.setUserId("USER-1");
//         request.setPackageName("Paket Pertama");
//         request.setQuota(10);
//         request.setStartDate(LocalDateTime.now().plusDays(1));
//         request.setEndDate(LocalDateTime.now().plusDays(2));

//         when(packageRepository.findLastIdByUserId("USER-1")).thenReturn(null); 

//         ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);
//         packageService.createPackage(request);

//         verify(packageRepository, times(1)).save(packageCaptor.capture());
//         assertEquals("PACK-USER-1-001", packageCaptor.getValue().getId());
//         assertEquals(0L, packageCaptor.getValue().getPrice());
//     }

//     /**
//      * Menguji {createPackage} untuk user yang sudah ada (ID inkremental).
//      * Memverifikasi ID diakhiri dengan nomor yang benar (misal: 007 -> 008).
//      */
//     @Test
//     public void testCreatePackage_Success_IncrementPackage() {
//         CreatePackageRequestDTO request = new CreatePackageRequestDTO();
//         request.setUserId("USER-2");
//         request.setPackageName("Paket Kedua");
//         request.setQuota(10);
//         request.setStartDate(LocalDateTime.now().plusDays(1));
//         request.setEndDate(LocalDateTime.now().plusDays(2));

//         when(packageRepository.findLastIdByUserId("USER-2")).thenReturn("PACK-USER-2-007"); 

//         ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);
//         packageService.createPackage(request);

//         verify(packageRepository, times(1)).save(packageCaptor.capture());
//         assertEquals("PACK-USER-2-008", packageCaptor.getValue().getId());
//     }

//     /**
//      * Menguji {createPackage} gagal karena validasi tanggal (End < Start).
//      */
//     @Test
//     public void testCreatePackage_Fail_InvalidDate() {
//         CreatePackageRequestDTO request = new CreatePackageRequestDTO();
//         request.setStartDate(LocalDateTime.now().plusDays(2));
//         request.setEndDate(LocalDateTime.now().plusDays(1)); 

//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             packageService.createPackage(request);
//         });
//         assertEquals("End date cannot be earlier than start date", e.getMessage());
//     }

//     /**
//      * Menguji {deletePackage} (soft delete) berhasil.
//      * Memverifikasi bahwa delete di-cascade ke Plan (soft delete)
//      * dan OQ (soft delete).
//      * 
//      * CATATAN: Sesuai Aturan 7, kapasitas Activity TIDAK dikembalikan
//      * saat package "Pending" dihapus, karena kapasitas belum diambil.
//      */
//     @Test
//     public void testDeletePackage_Success_WithCascade() {
//         UUID planId = mockPlanActive.getId();
//         Activity mockActivity = Activity.builder().id("ACT-001").capacity(20).build();
//         OrderedQuantity mockOQ = OrderedQuantity.builder()
//                 .id(UUID.randomUUID())
//                 .activityId("ACT-001")
//                 .orderedQuota(10)
//                 .build();

//         // Setup mock repositories
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(List.of(mockPlanActive));
//         when(orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId)).thenReturn(List.of(mockOQ));
//         // Activity repository tidak perlu di-setup karena tidak dipanggil
        
//         // Eksekusi method yang diuji
//         packageService.deletePackage("PACK-PENDING-001");
        
//         // Verifikasi Package di-soft-delete
//         verify(packageRepository, times(1)).save(mockPackagePending);
//         assertEquals("Deleted", mockPackagePending.getStatus()); 
        
//         // Verifikasi Plan di-soft-delete dan harga di-set ke 0
//         verify(planRepository, times(1)).saveAll(List.of(mockPlanActive));
//         assertEquals("Deleted", mockPlanActive.getStatus()); 
//         assertEquals(0L, mockPlanActive.getPrice());
        
//         // Verifikasi OrderedQuantity di-soft-delete
//         verify(orderedQuantityRepository, times(1)).save(mockOQ);
//         assertTrue(mockOQ.isDeleted()); 
        
//         // PERBAIKAN: Verifikasi Activity repository TIDAK dipanggil
//         // Sesuai Aturan 7: Kapasitas tidak dikembalikan untuk package "Pending"
//         verify(activityRepository, never()).findById(any());
//         verify(activityRepository, never()).save(any());
        
//         // Verifikasi kapasitas Activity tetap tidak berubah
//         assertEquals(20, mockActivity.getCapacity()); 
//     }
    
//     /**
//      * Menguji {deletePackage} berhasil untuk package yang tidak memiliki plan.
//      */
//     @Test
//     public void testDeletePackage_Success_NoPlans() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(Collections.emptyList()); 

//         packageService.deletePackage("PACK-PENDING-001");

//         verify(packageRepository, times(1)).save(mockPackagePending);
//         assertEquals("Deleted", mockPackagePending.getStatus());
//         verify(planRepository, never()).saveAll(any()); 
//         verify(orderedQuantityRepository, never()).save(any());
//     }

//     /**
//      * Menguji {deletePackage} gagal karena ID tidak ditemukan.
//      */
//     @Test
//     public void testDeletePackage_Fail_NotFound() {
//         when(packageRepository.findById("ID-SALAH")).thenReturn(Optional.empty());
//         assertThrows(NoSuchElementException.class, () -> {
//             packageService.deletePackage("ID-SALAH");
//         });
//     }

//     /**
//      * Menguji {deletePackage} gagal karena status package bukan "Pending".
//      */
//     @Test
//     public void testDeletePackage_Fail_NotPending() {
//         when(packageRepository.findById("PACK-PROCESSED-002")).thenReturn(Optional.of(mockPackageProcessed));
//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             packageService.deletePackage("PACK-PROCESSED-002");
//         });
//         assertEquals("Hanya package dengan status 'Pending' yang dapat dihapus.", e.getMessage());
//     }

//     /**
//      * Menguji {updatePackage} berhasil.
//      * Package "Pending" dan hanya memiliki plan berstatus "Deleted".
//      */
//     @Test
//     public void testUpdatePackage_Success_NoActivePlans() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(List.of(mockPlanDeleted)); 

//         UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
//         request.setPackageName("Nama Baru");
//         request.setQuota(50);
//         request.setStartDate(LocalDateTime.now().plusDays(5));
//         request.setEndDate(LocalDateTime.now().plusDays(15));
        
//         packageService.updatePackage("PACK-PENDING-001", request);

//         verify(packageRepository, times(1)).save(mockPackagePending);
//         assertEquals("Nama Baru", mockPackagePending.getPackageName());
//         assertEquals(50, mockPackagePending.getQuota());
//     }

//     /**
//      * Menguji {updatePackage} gagal karena package sudah memiliki plan aktif.
//      */
//     @Test
//     public void testUpdatePackage_Fail_HasActivePlans() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(List.of(mockPlanActive, mockPlanDeleted));
        
//         UpdatePackageRequestDTO request = new UpdatePackageRequestDTO(); 

//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             packageService.updatePackage("PACK-PENDING-001", request);
//         });
//         assertEquals("Package tidak dapat diubah karena telah memiliki plan.", e.getMessage());
//     }

//     /**
//      * Menguji {updatePackage} gagal karena status package bukan "Pending".
//      */
//     @Test
//     public void testUpdatePackage_Fail_NotPending() {
//         when(packageRepository.findById("PACK-PROCESSED-002")).thenReturn(Optional.of(mockPackageProcessed));
//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             packageService.updatePackage("PACK-PROCESSED-002", new UpdatePackageRequestDTO());
//         });
//         assertEquals("Hanya package dengan status 'Pending' yang dapat diubah.", e.getMessage());
//     }

//     /**
//      * Menguji {updatePackage} gagal karena validasi tanggal (End < Start).
//      */
//     @Test
//     public void testUpdatePackage_Fail_InvalidDate() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(Collections.emptyList());

//         UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
//         request.setStartDate(LocalDateTime.now().plusDays(2));
//         request.setEndDate(LocalDateTime.now().plusDays(1)); 

//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             packageService.updatePackage("PACK-PENDING-001", request);
//         });
//         assertEquals("End date tidak boleh lebih awal dari start date.", e.getMessage());
//     }
    
//     /**
//      * Menguji {processPackage} berhasil.
//      * Memverifikasi status berubah menjadi "Processed" dan harga akhir
//      * (dari total plan aktif) disimpan secara permanen.
//      */
//     @Test
//     public void testProcessPackage_Success() {
//         mockPlanActive.setStatus("Fulfilled"); 
//         mockPlanActive.setPrice(15000L);
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(List.of(mockPlanActive, mockPlanDeleted));

//         ArgumentCaptor<Package> packageCaptor = ArgumentCaptor.forClass(Package.class);

//         packageService.processPackage("PACK-PENDING-001");

//         verify(packageRepository, times(1)).save(packageCaptor.capture());
//         assertEquals("Processed", packageCaptor.getValue().getStatus());
//         assertEquals(15000L, packageCaptor.getValue().getPrice()); 
//     }

//     /**
//      * Menguji {processPackage} gagal karena tidak semua plan aktif "Fulfilled".
//      */
//     @Test
//     public void testProcessPackage_Fail_NotAllFulfilled() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(List.of(mockPlanActive)); 

//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             packageService.processPackage("PACK-PENDING-001");
//         });
//         assertEquals("All plans must be 'Fulfilled' to process the package.", e.getMessage());
//     }

//     /**
//      * Menguji {processPackage} gagal karena tidak ada plan aktif di dalam package.
//      */
//     @Test
//     public void testProcessPackage_Fail_NoActivePlans() {
//         when(packageRepository.findById("PACK-PENDING-001")).thenReturn(Optional.of(mockPackagePending));
//         when(planRepository.findByPackageEntityId("PACK-PENDING-001")).thenReturn(List.of(mockPlanDeleted));

//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             packageService.processPackage("PACK-PENDING-001");
//         });
//         assertEquals("Cannot process a package with no active plans.", e.getMessage());
//     }

//     /**
//      * Menguji {processPackage} gagal karena status package bukan "Pending".
//      */
//     @Test
//     public void testProcessPackage_Fail_NotPending() {
//         when(packageRepository.findById("PACK-PROCESSED-002")).thenReturn(Optional.of(mockPackageProcessed));
//         Exception e = assertThrows(IllegalStateException.class, () -> {
//             packageService.processPackage("PACK-PROCESSED-002");
//         });
//         assertEquals("Only 'Pending' packages can be processed.", e.getMessage());
//     }
// }