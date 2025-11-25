package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.external.UserProfileDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.OrderedActivityDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Implementasi dari {@link PlanService}.
 * Mengelola logika bisnis untuk membuat, mengambil, memperbarui, dan menghapus (soft delete)
 * entitas {@link Plan} serta validasi terkait.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    // Repositori untuk interaksi database
    private final PlanRepository planRepository;
    private final PackageRepository packageRepository;
    private final OrderedQuantityRepository orderedQuantityRepository;
    private final ActivityRepository activityRepository;
    private final ExternalApiService externalApiService;
    private final JwtUtils jwtUtils;

    private String getCurrentUserStringId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                return jwtUtils.getIdFromJwtToken(authHeader.substring(7));
            }
        }
        return null;
    }

    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream()
                .findFirst().map(GrantedAuthority::getAuthority).orElse("");
    }

    private boolean canAccessPackage(Package pkg) {
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
            "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
            return true;
        }

        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            // 1. Punya Sendiri
            if (pkg.getUserId().equals(currentUserId)) return true;

            // 2. Punya Vendor/Admin (Paket Publik)
            UserProfileDTO creator = externalApiService.getUserProfile(pkg.getUserId());
            if (creator != null) {
                String role = creator.getRoleName();
                return "Superadmin".equalsIgnoreCase(role) || 
                       "Tour Package Vendor".equalsIgnoreCase(role);
            }
            
        }
        return false;
    }
    /**
     * Membuat Plan baru di dalam sebuah Package.
     * Melakukan validasi status package, rentang tanggal, dan lokasi (untuk Akomodasi).
     */
    // @Override
    // public PlanResponseDTO createPlan(String packageId, CreatePlanRequestDTO request) {
    //     // Cari Package-nya
    //     Package packageEntity = packageRepository.findById(packageId)
    //             .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + packageId));

    //     // Validasi Status Package
    //     if (!"Pending".equalsIgnoreCase(packageEntity.getStatus())) {
    //         throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat ditambahkan plan.");
    //     }

    //     // Validasi Tanggal
    //     if (request.getEndDate().isBefore(request.getStartDate())) {
    //         throw new IllegalArgumentException("Plan end date cannot be earlier than plan start date.");
    //     }
    //     if (request.getStartDate().isBefore(packageEntity.getStartDate())) {
    //         throw new IllegalArgumentException("Plan start date cannot be earlier than package start date.");
    //     }
    //     if (request.getEndDate().isAfter(packageEntity.getEndDate())) {
    //         throw new IllegalArgumentException("Plan end date cannot be after package end date.");
    //     }

    //     // Validasi Lokasi akomodasi
    //     if ("Accommodation".equalsIgnoreCase(request.getActivityType())) {
    //         if (!request.getStartLocation().equals(request.getEndLocation())) {
    //             throw new IllegalArgumentException("Start location and end location must be the same for Accommodation.");
    //         }
    //     }

    //     // Buat dan simpan Plan baru
    //     Plan newPlan = Plan.builder()
    //             .packageEntity(packageEntity)
    //             .name(request.getName())
    //             .activityType(request.getActivityType())
    //             .price(0L) // Harga awal plan 0, di-update saat menambah activity
    //             .status("Unfulfilled") // Status default
    //             .startDate(request.getStartDate())
    //             .endDate(request.getEndDate())
    //             .startLocation(request.getStartLocation())
    //             .endLocation(request.getEndLocation())
    //             .build();
    //     planRepository.save(newPlan);

    //     // Return DTO
    //     return mapPlanToResponseDTO(newPlan);
    // }
    @Override
    public PlanResponseDTO createPlan(String packageId, CreatePlanRequestDTO request) {
        Package packageEntity = packageRepository.findById(packageId)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + packageId));

        // RBAC: Cek apakah user boleh akses paket ini (terutama Customer)
        if (!canAccessPackage(packageEntity)) {
            throw new SecurityException("Anda tidak memiliki akses ke package ini.");
        }
        
        // Tambahan: Jika Customer, pastikan paket ini BENAR-BENAR milik dia (bukan paket publik punya Admin)
        // Customer tidak boleh nambah plan ke paket orang lain/paket publik.
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();
        if ("Customer".equalsIgnoreCase(currentUserRole) && !packageEntity.getUserId().equals(currentUserId)) {
             throw new SecurityException("Customer hanya dapat menambahkan Plan ke paket milik sendiri.");
        }

        // Validasi Status Package
        if (!"Pending".equalsIgnoreCase(packageEntity.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat ditambahkan plan.");
        }

        // Validasi Tanggal
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("Plan end date cannot be earlier than plan start date.");
        }
        if (request.getStartDate().isBefore(packageEntity.getStartDate())) {
            throw new IllegalArgumentException("Plan start date cannot be earlier than package start date.");
        }
        if (request.getEndDate().isAfter(packageEntity.getEndDate())) {
            throw new IllegalArgumentException("Plan end date cannot be after package end date.");
        }

        // Validasi Lokasi
        if ("Accommodation".equalsIgnoreCase(request.getActivityType())) {
            if (!request.getStartLocation().equals(request.getEndLocation())) {
                throw new IllegalArgumentException("Start location and end location must be the same for Accommodation.");
            }
        }

        Plan newPlan = Plan.builder()
                .packageEntity(packageEntity)
                .name(request.getName())
                .activityType(request.getActivityType())
                .price(0L)
                .status("Unfulfilled")
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .startLocation(request.getStartLocation())
                .endLocation(request.getEndLocation())
                .build();
        
        planRepository.save(newPlan);
        return mapPlanToResponseDTO(newPlan);
    }

    /**
     * Mengambil detail lengkap dari sebuah Plan, termasuk daftar Ordered Activities
     * yang aktif (tidak di-soft-delete).
     * Metode ini juga menyinkronkan harga Plan jika tidak konsisten.
     */
    @Override
    public PlanDetailResponseDTO getPlanById(String planId) {
        // Cari Plan
        Plan plan = planRepository.findById(UUID.fromString(planId))
                .orElseThrow(() -> new NoSuchElementException("Plan not found with id: " + planId));

        // Jika plan sudah di-soft-delete, anggap tidak ditemukan
        if ("Deleted".equalsIgnoreCase(plan.getStatus())) {
            throw new NoSuchElementException("Plan not found with id: " + planId);
        }
        if (!canAccessPackage(plan.getPackageEntity())) {
            throw new SecurityException("Anda tidak memiliki akses untuk melihat detail plan ini.");
        }
        // Ambil Package terkait
        Package pkg = plan.getPackageEntity();

        // Ambil hanya Ordered Quantity yang aktif (isDeleted = false)
        List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
        List<OrderedActivityDTO> realActivities = new ArrayList<>();
        long calculatedTotalPrice = 0L; // Harga kalkulasi terbaru

        // Loop semua OQ aktif untuk membuat DTO aktivitas
        for (OrderedQuantity order : orders) {
            Activity activity = activityRepository.findById(order.getActivityId()).orElse(null);
            String activityName = (activity != null) ? activity.getActivityName() : "Unknown Activity";
            String activityIdStr = (activity != null) ? activity.getId() : order.getActivityId();
            
            // Tampilkan sisa kapasitas real-time dari Activity
            int sisaKapasitas = (activity != null) ? activity.getCapacity() : 0; // Tampilkan 0 jika activity hilang
            
            long totalForItem = order.getPrice() * order.getOrderedQuota();
            calculatedTotalPrice += totalForItem;
            realActivities.add(OrderedActivityDTO.builder()
                    .orderedQuantityId(order.getId())
                    .activityName(activityName)
                    .activityId(activityIdStr)
                    .startDate(order.getStartDate())
                    .endDate(order.getEndDate())
                    .price(order.getPrice())
                    .quota(sisaKapasitas) // Menampilkan sisa kapasitas real-time
                    .orderedQuota(order.getOrderedQuota())
                    .total(totalForItem)
                    .build());
        }

        // Sinkronisasi harga (jika harga di DB beda dengan kalkulasi OQ aktif)
        if (!plan.getPrice().equals(calculatedTotalPrice)) {
            plan.setPrice(calculatedTotalPrice);
            planRepository.save(plan);
        }

        // Buat DTO detail untuk response
        return PlanDetailResponseDTO.builder()
                .id(plan.getId().toString())
                .planName(plan.getName())
                .planStatus(plan.getStatus())
                .startDate(plan.getStartDate())
                .startLocation(plan.getStartLocation())
                .activityType(plan.getActivityType())
                .totalPrice(calculatedTotalPrice) // Menggunakan harga yang baru dikalkulasi
                .endDate(plan.getEndDate())
                .endLocation(plan.getEndLocation())
                .packageId(pkg.getId())
                .packageName(pkg.getPackageName())
                .packageStatus(pkg.getStatus()) // Kirim status package
                .activities(realActivities) // Kirim daftar OQ aktif
                .build();
    }

    /**
     * Memperbarui data sebuah Plan.
     * Validasi: Hanya bisa di-update jika status Package "Pending"
     * dan Plan belum memiliki Ordered Activities yang aktif.
     */
    @Override
    public PlanResponseDTO updatePlan(UUID planId, UpdatePlanRequestDTO request) {
        // Cari Plan
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new NoSuchElementException("Plan not found with id: " + planId));
        Package pkg = plan.getPackageEntity();

        String currentUserRole = getCurrentUserRole();
        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            throw new SecurityException("Customer tidak diizinkan mengupdate Plan.");
        }

        // Validasi Status Package
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya plan dari package berstatus 'Pending' yang dapat diubah.");
        }

        // Validasi Ordered Quantity (tidak boleh ada OQ aktif)
        var orderedActivities = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId);
        if (orderedActivities != null && !orderedActivities.isEmpty()) {
            throw new IllegalStateException("Plan tidak dapat diubah karena telah memiliki Ordered Activities.");
        }

        // Validasi Tanggal
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("Plan end date cannot be earlier than plan start date.");
        }
        if (request.getStartDate().isBefore(pkg.getStartDate())) {
            throw new IllegalArgumentException("Plan start date cannot be earlier than package start date.");
        }
        if (request.getEndDate().isAfter(pkg.getEndDate())) {
            throw new IllegalArgumentException("Plan end date cannot be after package end date.");
        }
        
        // Validasi Lokasi (berdasarkan tipe activity yg ada di plan)
        if ("Accommodation".equalsIgnoreCase(plan.getActivityType())) {
            if (!request.getStartLocation().equals(request.getEndLocation())) {
                throw new IllegalArgumentException("Start location and end location must be the same for Accommodation.");
            }
        }

        // Update field yang diizinkan
        plan.setName(request.getPlanName()); // Mapping planName DTO ke name Model
        plan.setStartDate(request.getStartDate());
        plan.setEndDate(request.getEndDate());
        plan.setStartLocation(request.getStartLocation());
        plan.setEndLocation(request.getEndLocation());

        // Simpan perubahan
        planRepository.save(plan);

        // Return DTO
        return mapPlanToResponseDTO(plan);
    }

    /**
     * Menghapus (soft delete) sebuah Plan.
     * Validasi: Hanya bisa jika status Package "Pending".
     * Aksi: (Aturan 7) TIDAK mengembalikan kapasitas, hanya soft-delete OQ.
     */
    @Override
    public void deletePlan(UUID planId) {
        // 1. Cari Plan
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new NoSuchElementException("Plan not found with id: " + planId));
        
        // 2. Cari Package
        Package pkg = plan.getPackageEntity();

        String currentUserRole = getCurrentUserRole();
        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            throw new SecurityException("Customer tidak diizinkan menghapus Plan.");
        }

        // 3. Validasi Status Package
        if (!"Pending".equalsIgnoreCase(pkg.getStatus().trim())) {
            throw new IllegalStateException("Hanya plan dari package berstatus 'Pending' yang dapat dihapus.");
        }

        // 4. Ambil semua OrderedQuantity terkait (yang belum di-soft-delete)
        List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId);
        
        if (orders != null && !orders.isEmpty()) {
            for (OrderedQuantity order : orders) {
                
                // --- (DIHAPUS) Sesuai Aturan 7 ---
                // (Kapasitas tidak dikembalikan saat 'Pending')
                // Activity activity = activityRepository.findById(order.getActivityId()).orElse(null);
                // if (activity != null) { ... }
                // ---

                // 6. Soft delete OrderedQuantity
                order.setDeleted(true);
                orderedQuantityRepository.save(order);
            }
        }

        // 7. Soft delete Plan itu sendiri
        plan.setStatus("Deleted");
        plan.setPrice(0L); // Reset harga plan yang dihapus
        planRepository.save(plan);
    }

    /**
     * Helper method untuk mengubah entitas Plan menjadi DTO respons ringkas.
     */
    private PlanResponseDTO mapPlanToResponseDTO(Plan plan) {
        return PlanResponseDTO.builder()
                .id(plan.getId().toString())
                .name(plan.getName())
                .activityType(plan.getActivityType())
                .price(plan.getPrice())
                .startDate(plan.getStartDate() != null ? plan.getStartDate().toString() : null)
                .endDate(plan.getEndDate() != null ? plan.getEndDate().toString() : null)
                .startLocation(plan.getStartLocation())
                .endLocation(plan.getEndLocation())
                .status(plan.getStatus())
                .build();
    }
}