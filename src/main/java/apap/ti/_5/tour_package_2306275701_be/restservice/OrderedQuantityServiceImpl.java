package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Implementasi dari {OrderedQuantityService}.
 * Mengelola logika untuk create, update, dan delete (soft delete)
 * {OrderedQuantity} serta memperbarui status dan harga Plan/Package terkait.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class OrderedQuantityServiceImpl implements OrderedQuantityService {

    // Repositori yang dibutuhkan untuk interaksi ke database
    private final OrderedQuantityRepository orderedQuantityRepository;
    private final PlanRepository planRepository;
    private final ActivityRepository activityRepository;
    private final JwtUtils jwtUtils;
    // Service lain untuk mengambil DTO Plan
    private final PlanService planService;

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

    private boolean canModifyPackage(Package pkg) {
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        // 1. Admin & Vendor: Boleh modify semua
        if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
            "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
            return true;
        }

        // 2. Customer: Hanya boleh modify punya sendiri
        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            if (currentUserId == null) return false;
            // Gunakan trim dan ignoreCase untuk keamanan ID
            return pkg.getUserId().trim().equalsIgnoreCase(currentUserId.trim());
        }
  
        return false;
    }
    /**
     * Membuat OrderedQuantity baru (menambahkan aktivitas ke plan).
     * Validasi:
     * 1. Status package harus "Pending".
     * 2. OrderedQuota <= Kapasitas Activity.
     * 3. Total OrderedQuota dalam Plan ini <= Kuota Package.
     * Aksi:
     * 1. Menyimpan OQ baru.
     * 2. TIDAK mengurangi kapasitas Activity.
     * 3. Memperbarui status Plan ini (Fulfilled/Unfulfilled).
     */
    @Override
    public PlanDetailResponseDTO createOrderedQuantity(CreateOrderedQuantityRequestDTO request) {
        // 1. Ambil entitas terkait
        Plan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new NoSuchElementException("Plan not found"));
        Activity activity = activityRepository.findById(request.getActivityId())
                .orElseThrow(() -> new NoSuchElementException("Activity not found"));
        
        Package pkg = plan.getPackageEntity();

        if (!canModifyPackage(pkg)) {
            throw new SecurityException("Anda tidak memiliki izin untuk menambahkan aktivitas ke paket ini.");
        }

        // 2. Validasi status package
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat ditambah activity.");
        }

        if (Boolean.TRUE.equals(activity.getIsDeleted())) { 
            throw new IllegalArgumentException("Activity yang dipilih sudah tidak aktif (Deleted).");
        }

        // 3. Validasi OQ vs Kapasitas Activity (Aturan 2)
        if (request.getOrderedQuota() > activity.getCapacity()) {
            throw new IllegalArgumentException("Ordered Quantity (" + request.getOrderedQuota() 
                + ") melebihi kapasitas Activity (" + activity.getCapacity() + ")");
        }

        if (request.getOrderedQuota() <= 0) {
             throw new IllegalArgumentException("Ordered Quantity harus lebih besar dari 0.");
        }
        
        // 4. Validasi OQ Plan vs Kuota Package (Aturan 1)
        List<OrderedQuantity> existingOrders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
        
        int currentTotalQuotaInPlan = existingOrders.stream()
                .mapToInt(OrderedQuantity::getOrderedQuota)
                .sum();
        
        int newTotalQuotaInPlan = currentTotalQuotaInPlan + request.getOrderedQuota();
        int packageQuota = pkg.getQuota();

        if (newTotalQuotaInPlan > packageQuota) {
            throw new IllegalArgumentException("Total Ordered Quantity (" + newTotalQuotaInPlan 
                + ") melebihi kuota Package (" + packageQuota + ")");
        }

        // 5. Buat OQ baru
        // 'quota' di OQ sekarang hanya snapshot sisa kapasitas saat itu
        int currentActivityCapacity = activity.getCapacity(); 

        OrderedQuantity newOrder = OrderedQuantity.builder()
                .planId(plan.getId())
                .activityId(activity.getId())
                .orderedQuota(request.getOrderedQuota())
                .quota(currentActivityCapacity) // Simpan kapasitas saat dipesan
                .price(activity.getPrice())
                .startDate(activity.getStartDate())
                .endDate(activity.getEndDate())
                .isDeleted(false)
                .build();
        
        orderedQuantityRepository.save(newOrder);

        // 6. (DIHAPUS) Kapasitas Activity TIDAK dikurangi (Aturan 4)
        // activity.setCapacity(newActivityCapacity);
        // activityRepository.save(activity);

        // 7. Update status dan harga Plan ini (Aturan 3)
        updatePlanStatusAndPrice(plan, pkg.getQuota());

        return planService.getPlanById(plan.getId().toString());
    }

    /**
     * Memperbarui kuota dari OrderedQuantity yang ada.
     * Validasi:
     * 1. Status package harus "Pending".
     * 2. Kuota baru <= Kapasitas Activity.
     * 3. Total Kuota baru Plan ini <= Kuota Package.
     * Aksi:
     * 1. Mengupdate OQ.
     * 2. TIDAK mengubah kapasitas Activity.
     * 3. Memperbarui status Plan ini (Fulfilled/Unfulfilled).
     */
    @Override
    public PlanDetailResponseDTO updateOrderedQuantity(UUID orderedQuantityId, UpdateOrderedQuantityRequestDTO request) {
        // 1. Ambil entitas terkait
        OrderedQuantity order = orderedQuantityRepository.findById(orderedQuantityId)
                .orElseThrow(() -> new NoSuchElementException("Ordered Quantity not found"));

        if (order.isDeleted()) {
            throw new NoSuchElementException("Ordered Quantity not found");
        }

        Plan plan = planRepository.findById(order.getPlanId())
                .orElseThrow(() -> new NoSuchElementException("Plan not found"));
        Activity activity = activityRepository.findById(order.getActivityId())
                .orElseThrow(() -> new NoSuchElementException("Activity not found"));
        Package pkg = plan.getPackageEntity();

        if (!canModifyPackage(pkg)) {
            throw new SecurityException("Anda tidak memiliki izin untuk mengubah aktivitas di paket ini.");
        }

        // 2. Validasi status package
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat diubah.");
        }

        int kuotaBaru = request.getOrderedQuota();
        int kuotaLama = order.getOrderedQuota();

        if (kuotaBaru <= 0) {
             throw new IllegalArgumentException("Ordered Quantity harus lebih besar dari 0.");
        }

        // 3. Validasi OQ vs Kapasitas Activity (Aturan 2)
        if (kuotaBaru > activity.getCapacity()) {
             throw new IllegalArgumentException("Ordered Quantity (" + kuotaBaru 
                + ") melebihi sisa kapasitas Activity (" + activity.getCapacity() + ").");
        }
        
        // 4. Validasi OQ Plan vs Kuota Package (Aturan 1)
        List<OrderedQuantity> existingOrders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
        int currentTotalQuotaInPlan = existingOrders.stream()
                .mapToInt(OrderedQuantity::getOrderedQuota)
                .sum();
        
        int newTotalQuotaInPlan = (currentTotalQuotaInPlan - kuotaLama) + kuotaBaru;
        int packageQuota = pkg.getQuota();

        if (newTotalQuotaInPlan > packageQuota) {
            throw new IllegalArgumentException("Total Ordered Quantity (" + newTotalQuotaInPlan 
                + ") melebihi kuota Package (" + packageQuota + ")");
        }

        // 5. (DIHAPUS) Kapasitas Activity TIDAK diupdate (Aturan 4)

        // 6. Update Ordered Quantity
        order.setOrderedQuota(kuotaBaru);
        order.setQuota(activity.getCapacity()); // Update snapshot kapasitas
        orderedQuantityRepository.save(order);

        // 7. Update status dan harga Plan ini (Aturan 3)
        updatePlanStatusAndPrice(plan, pkg.getQuota());

        return planService.getPlanById(plan.getId().toString());
    }

    /**
     * Menghapus (soft delete) sebuah OrderedQuantity berdasarkan ID-nya.
     * Aksi:
     * 1. Melakukan soft delete (set isDeleted = true).
     * 2. TIDAK mengembalikan kapasitas ke Activity (Aturan 7).
     * 3. Memperbarui status Plan ini (Fulfilled/Unfulfilled).
     */
    @Override
    public PlanDetailResponseDTO deleteOrderedQuantity(UUID orderedQuantityId) {
        // 1. Ambil entitas terkait
        OrderedQuantity order = orderedQuantityRepository.findById(orderedQuantityId)
                .orElseThrow(() -> new NoSuchElementException("Ordered Quantity not found"));

        if (order.isDeleted()) {
            throw new NoSuchElementException("Ordered Quantity not found");
        }

        Plan plan = planRepository.findById(order.getPlanId())
                .orElseThrow(() -> new NoSuchElementException("Plan not found"));
        
        Package pkg = plan.getPackageEntity();

        if (!canModifyPackage(pkg)) {
            throw new SecurityException("Anda tidak memiliki izin untuk menghapus aktivitas di paket ini.");
        }
        
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya dapat menghapus dari package berstatus 'Pending'.");
        }

        // 2. (DIHAPUS) Kapasitas TIDAK dikembalikan (Aturan 7)
        // Activity activity = activityRepository.findById(order.getActivityId()).orElse(null);
        // if (activity != null) { ... }

        // 3. Lakukan SOFT DELETE
        order.setDeleted(true);
        orderedQuantityRepository.save(order);

        // 4. Update status dan harga Plan ini (Aturan 3)
        updatePlanStatusAndPrice(plan, pkg.getQuota());

        return planService.getPlanById(plan.getId().toString());
    }

    /**
     * Helper method untuk mengkalkulasi ulang harga dan status SATU Plan
     * berdasarkan OrderedQuantity yang aktif di dalamnya.
     * Sesuai Aturan 1 & 3.
     */
    private void updatePlanStatusAndPrice(Plan plan, int packageQuota) {
        // Ambil semua OQ yang aktif (tidak di-soft-delete) untuk plan ini
        List<OrderedQuantity> allActiveOrders =
                orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());

        // Hitung total kuota yang terpakai di plan ini
        int finalTotalQuota = allActiveOrders.stream()
                .mapToInt(OrderedQuantity::getOrderedQuota)
                .sum();
        
        // Hitung total harga baru untuk plan ini
        long newPlanTotalPrice = allActiveOrders.stream()
                .mapToLong(order -> order.getPrice() * order.getOrderedQuota())
                .sum();

        // Update Status Plan (Aturan 3)
        // Status dicek: Total OQ di Plan ini vs Kuota Package
        if (finalTotalQuota == packageQuota) {
            plan.setStatus("Fulfilled");
        } else {
            plan.setStatus("Unfulfilled");
        }

        // Update Total Harga Plan
        plan.setPrice(newPlanTotalPrice);
        planRepository.save(plan);
    }

    // /**
    //  * Helper method (baru) untuk mengkalkulasi ulang status semua plan dalam 1 package
    //  * dan harga individual setiap plan.
    //  */
    // private void updateAllPlansInPackage(Package pkg) {
    //     int packageQuota = pkg.getQuota();
    //     List<Plan> allPlansInPackage = planRepository.findByPackageEntityId(pkg.getId());

    //     // Hitung total OQ di seluruh package
    //     int currentTotalQuotaInPackage = 0;
    //     for (Plan p : allPlansInPackage) {
    //         if (!"Deleted".equalsIgnoreCase(p.getStatus())) {
    //             currentTotalQuotaInPackage += orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(p.getId())
    //                     .stream()
    //                     .mapToInt(OrderedQuantity::getOrderedQuota)
    //                     .sum();
    //         }
    //     }

    //     // Tentukan status global baru (Fulfilled jika total OQ = kuota package)
    //     String newGlobalStatus = (currentTotalQuotaInPackage == packageQuota) ? "Fulfilled" : "Unfulfilled";

    //     // Loop semua plan dan update status global + harga individualnya
    //     for (Plan plan : allPlansInPackage) {
    //         // Hanya update plan yang tidak di-soft-delete
    //         if (!"Deleted".equalsIgnoreCase(plan.getStatus())) {
                
    //             // Ambil semua OQ aktif hanya untuk plan ini
    //             List<OrderedQuantity> allActiveOrdersInPlan =
    //                     orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());

    //             // Hitung harga hanya untuk plan ini
    //             long newPlanTotalPrice = allActiveOrdersInPlan.stream()
    //                     .mapToLong(order -> order.getPrice() * order.getOrderedQuota())
    //                     .sum();

    //             // Set status global baru ke plan ini
    //             plan.setStatus(newGlobalStatus);
                
    //             // Set harga individual plan
    //             plan.setPrice(newPlanTotalPrice);
                
    //             // Simpan perubahan untuk plan ini
    //             planRepository.save(plan);
    //         }
    //     }
    // }
}