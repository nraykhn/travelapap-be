package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import jakarta.transaction.Transactional;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDate;
import java.time.LocalDateTime; // Gunakan ini untuk validasi waktu yang lebih presisi
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class PackageServiceImpl implements PackageService {

    private final PackageRepository packageRepository;
    private final PlanRepository planRepository;
    private final ActivityRepository activityRepository;
    private final OrderedQuantityRepository orderedQuantityRepository;
    private final ExternalApiService externalApiService;
    private final JwtUtils jwtUtils;

    // --- HELPER METHODS ---
    private String getCurrentUserStringId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                return jwtUtils.getIdFromJwtToken(token);
            }
        }
        return null;
    }

    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .orElse("");
    }

    // --- MAIN METHODS ---

    @Override
    public List<PackageResponseDTO> getAllPackages() {
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        // 1. Ambil Semua Package (Sorted startDate ASC sesuai Backlog)
        List<Package> allPackages = packageRepository.findAll(Sort.by(Sort.Direction.ASC, "startDate"));

        // 2. Prefetch List Admin & Vendor IDs jika Customer
        // Ini solusi performa & security agar Customer bisa lihat paket Vendor/Admin
        List<String> trustedIds;
        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            trustedIds = externalApiService.getAdminAndVendorIds();
        } else {
            trustedIds = new ArrayList<>();
        }

        return allPackages.stream()
            .filter(pkg -> {
                // Filter Soft Delete
                if ("Deleted".equalsIgnoreCase(pkg.getStatus())) return false;

                // RBAC: Superadmin & Vendor lihat semua
                if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
                    "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
                    return true;
                }

                // RBAC: Customer
                if ("Customer".equalsIgnoreCase(currentUserRole)) {
                    // A. Milik Sendiri
                    if (pkg.getUserId().equals(currentUserId)) return true;
                    // B. Milik Admin/Vendor (Cek apakah ID ada di trusted list)
                    if (trustedIds.contains(pkg.getUserId())) return true;
                    
                    return false;
                }
                return false;
            })
            .map(this::mapPackageToDynamicResponseDTO)
            .collect(Collectors.toList());
    }

    // @Override
    // public PackageDetailResponseDTO getDetailById(String id) {
    //     Package pkg = packageRepository.findById(id)
    //             .orElseThrow(() -> new NoSuchElementException("Package dengan ID " + id + " tidak ditemukan."));

    //     if ("Deleted".equalsIgnoreCase(pkg.getStatus())) {
    //         throw new NoSuchElementException("Package dengan ID " + id + " tidak ditemukan.");
    //     }

    //     String currentUserId = getCurrentUserStringId();
    //     String currentUserRole = getCurrentUserRole();

    //     // RBAC Check
    //     boolean isAuthorized = false;

    //     if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
    //         "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
    //         isAuthorized = true;
    //     } else if ("Customer".equalsIgnoreCase(currentUserRole)) {
    //         // A. Milik Sendiri
    //         if (pkg.getUserId().equals(currentUserId)) {
    //             isAuthorized = true;
    //         } else {
    //             // B. Milik Admin/Vendor
    //             // Kita gunakan method getAdminAndVendorIds() lagi agar konsisten
    //             List<String> trustedIds = externalApiService.getAdminAndVendorIds();
    //             if (trustedIds.contains(pkg.getUserId())) {
    //                 isAuthorized = true;
    //             }
    //         }
    //     }

    //     if (!isAuthorized) {
    //         throw new SecurityException("Anda tidak memiliki akses untuk melihat detail package ini.");
    //     }

    //     // Ambil Plans
    //     List<PlanResponseDTO> planDTOs = planRepository.findByPackageEntityId(id).stream()
    //             .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
    //             .map(plan -> PlanResponseDTO.builder()
    //                     .id(plan.getId().toString())
    //                     .name(plan.getName())
    //                     .activityType(plan.getActivityType())
    //                     .price(plan.getPrice())
    //                     .startDate(plan.getStartDate().toString())
    //                     .endDate(plan.getEndDate().toString())
    //                     .startLocation(plan.getStartLocation())
    //                     .endLocation(plan.getEndLocation())
    //                     .status(plan.getStatus())
    //                     .build())
    //             .collect(Collectors.toList());

    //     // Hitung Harga Display
    //     long currentPrice = pkg.getPrice();
    //     if ("Pending".equalsIgnoreCase(pkg.getStatus())) {
    //         currentPrice = planDTOs.stream().mapToLong(PlanResponseDTO::getPrice).sum();
    //     }

    //     return PackageDetailResponseDTO.builder()
    //             .id(pkg.getId())
    //             .packageName(pkg.getPackageName())
    //             .userId(pkg.getUserId())
    //             .quota(pkg.getQuota())
    //             .price(currentPrice)
    //             .status(pkg.getStatus())
    //             .startDate(pkg.getStartDate().toString())
    //             .endDate(pkg.getEndDate().toString())
    //             .plans(planDTOs)
    //             .build();
    // }

    @Override
    public PackageDetailResponseDTO getDetailById(String id) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package dengan ID " + id + " tidak ditemukan."));

        if ("Deleted".equalsIgnoreCase(pkg.getStatus())) {
            throw new NoSuchElementException("Package dengan ID " + id + " tidak ditemukan.");
        }

        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        // 1. RBAC Check View Package (Tetap)
        boolean isAuthorized = false;
        if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
            "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
            isAuthorized = true;
        } else if ("Customer".equalsIgnoreCase(currentUserRole)) {
            // A. Milik Sendiri
            if (pkg.getUserId().equals(currentUserId)) {
                isAuthorized = true;
            } else {
                // B. Milik Admin/Vendor (Boleh lihat package detail, TAPI NANTI KITA FILTER PLAN-NYA)
                List<String> trustedIds = externalApiService.getAdminAndVendorIds();
                if (trustedIds.contains(pkg.getUserId())) {
                    isAuthorized = true;
                }
            }
        }

        if (!isAuthorized) {
            throw new SecurityException("Anda tidak memiliki akses untuk melihat detail package ini.");
        }

        // 2. Ambil Plans & Filter Sesuai RBAC Plan (PERBAIKAN DISINI)
        List<PlanResponseDTO> planDTOs = planRepository.findByPackageEntityId(id).stream()
                .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
                .filter(plan -> {
                    // Rule Backlog: Customer hanya dapat melihat Plans dari package yang dibuat sendiri
                    if ("Customer".equalsIgnoreCase(currentUserRole)) {
                        // Cek kepemilikan package. 
                        // Jika package ini bukan milik customer login, maka dia TIDAK boleh lihat plan-nya.
                        return pkg.getUserId().trim().equalsIgnoreCase(currentUserId);
                    }
                    return true; // Admin/Vendor boleh lihat semua plan
                })
                .map(plan -> PlanResponseDTO.builder()
                        .id(plan.getId().toString())
                        .name(plan.getName())
                        .activityType(plan.getActivityType())
                        .price(plan.getPrice())
                        .startDate(plan.getStartDate().toString())
                        .endDate(plan.getEndDate().toString())
                        .startLocation(plan.getStartLocation())
                        .endLocation(plan.getEndLocation())
                        .status(plan.getStatus())
                        .build())
                .collect(Collectors.toList());

        // 3. Hitung Harga Display
        long currentPrice = pkg.getPrice();
        if ("Pending".equalsIgnoreCase(pkg.getStatus())) {
            // Hitung total harga dari plan yang *visible*
            currentPrice = planDTOs.stream().mapToLong(PlanResponseDTO::getPrice).sum();
        }

        return PackageDetailResponseDTO.builder()
                .id(pkg.getId())
                .packageName(pkg.getPackageName())
                .userId(pkg.getUserId())
                .quota(pkg.getQuota())
                .price(currentPrice)
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate().toString())
                .endDate(pkg.getEndDate().toString())
                .plans(planDTOs) // List plan yang sudah difilter
                .build();
    }
    
    @Override
    public PackageResponseDTO createPackage(CreatePackageRequestDTO request) {
        // Validasi Null
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }

        // Validasi: Start Date >= Now (Backlog: startDate ≥ now)
        // Gunakan LocalDateTime.now() untuk presisi
        if (request.getStartDate().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }

        // Validasi: End Date > Start Date (Backlog: startDate < endDate)
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new IllegalArgumentException("End date must be after start date");
        }

        // Validasi: Quota > 0
        if (request.getQuota() == null || request.getQuota() <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }

        // --- ID Generation Logic (Format: PKG-{YYYYMMDD}-{XXX}) ---
        LocalDate now = LocalDate.now();
        String dateStr = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "PKG-" + dateStr + "-";
        String lastId = packageRepository.findLastIdByPrefix(prefix);
        
        int nextNumber = 1;
        if (lastId != null) {
            try {
                String lastNumberStr = lastId.substring(lastId.length() - 3);
                nextNumber = Integer.parseInt(lastNumberStr) + 1;
            } catch (NumberFormatException e) {
                nextNumber = 1;
            }
        }
        String packageId = prefix + String.format("%03d", nextNumber);

        // Ambil User ID dari Token
        String creatorUserId = getCurrentUserStringId();

        Package newPackage = Package.builder()
                .id(packageId)
                .packageName(request.getPackageName())
                .userId(creatorUserId)
                .quota(request.getQuota())
                .price(0L) // Harga awal 0
                .status("Pending") // Backlog: Status default package baru adalah Pending
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        
        packageRepository.save(newPackage);
        return mapPackageToResponseDTO(newPackage);
    }

    @Override
    public PackageResponseDTO updatePackage(String id, UpdatePackageRequestDTO request) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));

        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        // Validasi Status Pending
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat diubah.");
        }

        // Validasi RBAC Update
        if ("Customer".equalsIgnoreCase(currentUserRole) && !pkg.getUserId().equals(currentUserId)) {
            throw new SecurityException("Anda hanya dapat mengupdate package buatan sendiri.");
        }

        // Validasi: Tidak boleh ada Plan Aktif
        List<Plan> plans = planRepository.findByPackageEntityId(id);
        boolean hasActivePlans = plans.stream().anyMatch(p -> !"Deleted".equalsIgnoreCase(p.getStatus()));
        if (hasActivePlans) {
            throw new IllegalStateException("Package tidak dapat diubah karena telah memiliki plan.");
        }

        // Validasi Input
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }
        if (request.getQuota() == null || request.getQuota() <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }
        // Validasi: Start Date >= Now
        if (request.getStartDate().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        // Validasi: End Date > Start Date
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new IllegalArgumentException("End date must be after start date");
        }

        // Update Field
        pkg.setPackageName(request.getPackageName());
        pkg.setQuota(request.getQuota());
        pkg.setStartDate(request.getStartDate());
        pkg.setEndDate(request.getEndDate());
        
        packageRepository.save(pkg);

        return mapPackageToDynamicResponseDTO(pkg);
    }

    @Override
    public void deletePackage(String id) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));
            
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();
        
        // Validasi Status
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat dihapus.");
        }

        // Validasi RBAC Delete
        if ("Customer".equalsIgnoreCase(currentUserRole) && !pkg.getUserId().equals(currentUserId)) {
            throw new SecurityException("Anda hanya dapat menghapus package buatan sendiri.");
        }

        // Soft Delete Plans & Orders
        List<Plan> plans = planRepository.findByPackageEntityId(id);
        if (plans != null && !plans.isEmpty()) {
            for (Plan plan : plans) {
                // Soft delete orders
                List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
                orders.forEach(order -> {
                    order.setDeleted(true);
                    orderedQuantityRepository.save(order);
                });
                
                // Soft delete plan
                plan.setStatus("Deleted");
                plan.setPrice(0L);
            }
            planRepository.saveAll(plans);
        }
        
        // Soft delete package
        pkg.setStatus("Deleted");
        packageRepository.save(pkg);
    }

    // @Override
    // public PackageResponseDTO processPackage(String id) {
    //     Package pkg = packageRepository.findById(id)
    //             .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));
        
    //     String currentUserRole = getCurrentUserRole();
    //     String currentUserId = getCurrentUserStringId();

    //     // 1. Validasi: Hanya Customer
    //     if (!"Customer".equalsIgnoreCase(currentUserRole)) {
    //          throw new SecurityException("Hanya Customer yang dapat memproses package.");
    //     }
    //     // 2. Validasi: Hanya Pemilik
    //     if (!pkg.getUserId().equals(currentUserId)) {
    //         throw new SecurityException("Anda hanya dapat memproses package milik sendiri.");
    //     }
    //     // 3. Validasi: Status Pending
    //     if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
    //         throw new IllegalStateException("Only 'Pending' packages can be processed.");
    //     }

    //     List<Plan> activePlans = planRepository.findByPackageEntityId(id).stream()
    //             .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
    //             .collect(Collectors.toList());

    //     // 4. Validasi: Minimal 1 Plan
    //     if (activePlans.isEmpty()) {
    //         throw new IllegalStateException("Cannot process a package with no active plans.");
    //     }

    //     // 5. Validasi: Semua Plan harus Fulfilled
    //     boolean allFulfilled = activePlans.stream()
    //             .allMatch(plan -> "Fulfilled".equalsIgnoreCase(plan.getStatus()));
    //     if (!allFulfilled) {
    //         throw new IllegalStateException("All plans must be 'Fulfilled' to process the package.");
    //     }
        
    //     // 6. Kurangi Kapasitas Activity (Finalizing)
    //     for (Plan plan : activePlans) {
    //         List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
    //         for (OrderedQuantity order : orders) {
    //             Activity activity = activityRepository.findById(order.getActivityId())
    //                     .orElseThrow(() -> new IllegalStateException("Activity not found"));
                
    //             int newCapacity = activity.getCapacity() - order.getOrderedQuota();
    //             if (newCapacity < 0) {
    //                   throw new IllegalStateException("Failed to process: Capacity insufficient for " + activity.getActivityName());
    //             }
                
    //             activity.setCapacity(newCapacity);
    //             activityRepository.save(activity);
    //         }
    //     }

    //     long totalPackagePrice = activePlans.stream().mapToLong(Plan::getPrice).sum();
        
    //     // 7. Update Status & Price
    //     pkg.setStatus("Waiting for Payment");
    //     pkg.setPrice(totalPackagePrice);
    //     packageRepository.save(pkg);

    //     // --- TODO: INTEGRASI BILL MODULE ---
    //     // Backlog: "Setelah package diproses makan akan membuat bill pada modul bill"
    //     // Karena kamu belum provide method createBill di ExternalApiService, 
    //     // silakan tambahkan pemanggilan service bill di sini.
    //     // Contoh:
    //     // externalApiService.createBill(pkg.getId(), totalPackagePrice, pkg.getUserId());

    //     return mapPackageToResponseDTO(pkg);
    // }

    @Override
    public PackageResponseDTO processPackage(String id) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));
        
        String currentUserRole = getCurrentUserRole();
        String currentUserId = getCurrentUserStringId();

        // 1. RBAC: Hanya Customer yang bisa process (Checkout)
        if (!"Customer".equalsIgnoreCase(currentUserRole)) {
             throw new SecurityException("Hanya Customer yang dapat memproses package.");
        }
        
        // 2. Validasi Kepemilikan Paket (REVISI)
        // Customer boleh proses paket sendiri ATAU paket Admin/Vendor.
        // Customer TIDAK BOLEH proses paket customer lain.
        boolean isOwnPackage = pkg.getUserId().trim().equalsIgnoreCase(currentUserId);
        boolean isTrustedPackage = false;
        
        if (!isOwnPackage) {
             // Cek apakah pemilik paket adalah Admin/Vendor
             List<String> trustedIds = externalApiService.getAdminAndVendorIds();
             if (trustedIds != null && trustedIds.contains(pkg.getUserId())) {
                 isTrustedPackage = true;
             }
        }
        
        if (!isOwnPackage && !isTrustedPackage) {
             throw new SecurityException("Anda tidak dapat memproses package milik customer lain.");
        }

        // 3. Validasi Status Pending
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Only 'Pending' packages can be processed.");
        }

        List<Plan> activePlans = planRepository.findByPackageEntityId(id).stream()
                .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
                .collect(Collectors.toList());

        if (activePlans.isEmpty()) {
            throw new IllegalStateException("Cannot process a package with no active plans.");
        }

        // 4. Validasi: Semua Plan harus Fulfilled
        boolean allFulfilled = activePlans.stream()
                .allMatch(plan -> "Fulfilled".equalsIgnoreCase(plan.getStatus()));
        if (!allFulfilled) {
            throw new IllegalStateException("All plans must be 'Fulfilled' to process the package.");
        }
        
        // 5. FINALISASI & PENGURANGAN KAPASITAS ACTIVITY
        for (Plan plan : activePlans) {
            List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
            for (OrderedQuantity order : orders) {
                Activity activity = activityRepository.findById(order.getActivityId())
                        .orElseThrow(() -> new IllegalStateException("Activity not found"));
                
                // VALIDASI KRUSIAL: Cek sisa kapasitas Activity SEKARANG
                // Jika sisa kapasitas < order.qty, lempar error (Rebutan kuota)
                int currentCapacity = activity.getCapacity();
                int quantityToBook = order.getOrderedQuota();
                
                if (currentCapacity < quantityToBook) {
                     // Pesan Error Spesifik agar FE bisa menampilkan pesan yang jelas
                     throw new IllegalStateException("Gagal memproses: Kapasitas untuk aktivitas '" + 
                         activity.getActivityName() + "' tidak mencukupi. Tersisa: " + currentCapacity + 
                         ", Dibutuhkan: " + quantityToBook);
                }
                
                // Kurangi Kapasitas
                activity.setCapacity(currentCapacity - quantityToBook);
                activityRepository.save(activity);
            }
        }

        long totalPackagePrice = activePlans.stream().mapToLong(Plan::getPrice).sum();
        
        // 6. Update Status & Price
        pkg.setStatus("Waiting for Payment");
        pkg.setPrice(totalPackagePrice);
        packageRepository.save(pkg);

        // TODO: Create Bill via External Service
        try {
            // Memanggil External Service untuk membuat tagihan
            // Parameter: (customerId, packageId, amount, description)
            externalApiService.createBill(
                currentUserId,          // Gunakan ID Customer yang sedang login/memproses
                pkg.getId(),            // ID Paket sebagai Service Reference
                totalPackagePrice,      // Total Harga
                pkg.getPackageName()    // Nama Paket sebagai Deskripsi
            );
            
        } catch (Exception e) {
            // PENTING: Exception Handler untuk Rollback
            // Jika request ke Bill Service gagal (misal server mati, timeout),
            // kita lempar RuntimeException agar @Transactional me-rollback perubahan di atas.
            // (Status paket kembali "Pending", kuota activity kembali utuh).
            throw new IllegalStateException("Gagal membuat tagihan (Bill Service Error). Proses dibatalkan. Detail: " + e.getMessage());
        }

        return mapPackageToResponseDTO(pkg);
    }

    // Helper Mapping
    private PackageResponseDTO mapPackageToDynamicResponseDTO(Package pkg) {
        long currentPrice = 0L;
        if ("Pending".equalsIgnoreCase(pkg.getStatus())) {
            List<Plan> plans = planRepository.findByPackageEntityId(pkg.getId());
            currentPrice = plans.stream()
                    .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
                    .mapToLong(Plan::getPrice)
                    .sum();
        } else {
            currentPrice = pkg.getPrice();
        }
        return PackageResponseDTO.builder()
                .id(pkg.getId())
                .userId(pkg.getUserId())
                .packageName(pkg.getPackageName())
                .quota(pkg.getQuota())
                .price(currentPrice)
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate())
                .endDate(pkg.getEndDate())
                .build();
    }

    private PackageResponseDTO mapPackageToResponseDTO(Package pkg) {
        return PackageResponseDTO.builder()
                .id(pkg.getId())
                .userId(pkg.getUserId())
                .packageName(pkg.getPackageName())
                .quota(pkg.getQuota())
                .price(pkg.getPrice())
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate())
                .endDate(pkg.getEndDate())
                .build();
    }

    @Override
    public PackageResponseDTO confirmPayment(String packageId) {
        // 1. Cari Package
        Package pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + packageId));

        // 2. Validasi Status Saat Ini
        // Hanya paket yang sedang menunggu pembayaran yang bisa dikonfirmasi
        if (!"Waiting for Payment".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Package status must be 'Waiting for Payment' to confirm payment. Current status: " + pkg.getStatus());
        }

        // 3. Update Status
        pkg.setStatus("Payment Confirmed");
        packageRepository.save(pkg);

        // 4. Return DTO
        return mapPackageToResponseDTO(pkg);
    }
}