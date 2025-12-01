package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.OrderedActivityDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private final PlanRepository planRepository;
    private final PackageRepository packageRepository;
    private final OrderedQuantityRepository orderedQuantityRepository;
    private final ActivityRepository activityRepository;
    private final ExternalApiService externalApiService;
    private final JwtUtils jwtUtils;

    // --- HELPER METHODS ---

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

    /**
     * Cek hak akses untuk MELIHAT (View)
     * Requirement: Customer hanya dapat melihat Plans dari package yang dibuat sendiri.
     */
    private boolean canViewPlan(Package pkg) {
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        // 1. Admin/Vendor: Bisa lihat semua
        if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
            "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
            return true;
        }

        // 2. Customer
        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            // Customer HANYA boleh lihat Plan dari package miliknya sendiri
            if (currentUserId == null) return false;
            return pkg.getUserId().trim().equalsIgnoreCase(currentUserId.trim());
        }
        
        return false;
    }

    /**
     * Cek hak akses untuk MENGUBAH (Create/Update/Delete)
     */
    private boolean canModifyPackage(Package pkg) {
        String currentUserId = getCurrentUserStringId();
        String currentUserRole = getCurrentUserRole();

        // 1. Admin/Vendor: Bisa ubah semua
        if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
            "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
            return true;
        }

        // 2. Customer: HANYA bisa ubah punya sendiri
        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            if (currentUserId == null) return false;
            return pkg.getUserId().trim().equalsIgnoreCase(currentUserId.trim());
        }
        
        return false;
    }

    // --- CORE METHODS ---

    @Override
    public PlanResponseDTO createPlan(String packageId, CreatePlanRequestDTO request) {
        Package packageEntity = packageRepository.findById(packageId)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + packageId));

        // 1. Validasi RBAC (Customer hanya boleh create di package sendiri)
        if (!canModifyPackage(packageEntity)) {
            throw new SecurityException("Anda tidak memiliki izin untuk menambahkan Plan ke package ini.");
        }

        // 2. Validasi Status Package (Harus Pending)
        if (!"Pending".equalsIgnoreCase(packageEntity.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat ditambahkan plan.");
        }

        // 3. Validasi Tanggal (Start < End)
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new IllegalArgumentException("Plan end date must be after plan start date.");
        }
        
        // 4. Validasi Range Tanggal (Plan harus dalam range Package)
        if (request.getStartDate().isBefore(packageEntity.getStartDate())) {
             throw new IllegalArgumentException("Plan start date cannot be earlier than package start date.");
        }
        if (request.getEndDate().isAfter(packageEntity.getEndDate())) {
             throw new IllegalArgumentException("Plan end date cannot be after package end date.");
        }

        // 5. Validasi Lokasi (Khusus Accommodation)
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
                .status("Unfulfilled") // Sesuai Backlog
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .startLocation(request.getStartLocation())
                .endLocation(request.getEndLocation())
                .build();
        
        planRepository.save(newPlan);
        return mapPlanToResponseDTO(newPlan);
    }

    @Override
    public PlanDetailResponseDTO getPlanById(String planId) {
        Plan plan = planRepository.findById(UUID.fromString(planId))
                .orElseThrow(() -> new NoSuchElementException("Plan not found with id: " + planId));

        if ("Deleted".equalsIgnoreCase(plan.getStatus())) {
            throw new NoSuchElementException("Plan not found with id: " + planId);
        }

        // RBAC View: Customer tidak boleh lihat plan orang lain (termasuk Admin/Vendor)
        if (!canViewPlan(plan.getPackageEntity())) {
            throw new SecurityException("Anda tidak memiliki akses untuk melihat detail plan ini.");
        }

        Package pkg = plan.getPackageEntity();
        List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
        List<OrderedActivityDTO> realActivities = new ArrayList<>();
        long calculatedTotalPrice = 0L;

        for (OrderedQuantity order : orders) {
            Activity activity = activityRepository.findById(order.getActivityId()).orElse(null);
            String activityName = (activity != null) ? activity.getActivityName() : "Unknown Activity";
            String activityIdStr = (activity != null) ? activity.getId() : order.getActivityId();
            int sisaKapasitas = (activity != null) ? activity.getCapacity() : 0;
            
            long totalForItem = order.getPrice() * order.getOrderedQuota();
            calculatedTotalPrice += totalForItem;
            
            realActivities.add(OrderedActivityDTO.builder()
                    .orderedQuantityId(order.getId())
                    .activityName(activityName)
                    .activityId(activityIdStr)
                    .startDate(order.getStartDate())
                    .endDate(order.getEndDate())
                    .price(order.getPrice())
                    .quota(sisaKapasitas)
                    .orderedQuota(order.getOrderedQuota())
                    .total(totalForItem)
                    .build());
        }

        if (!plan.getPrice().equals(calculatedTotalPrice)) {
            plan.setPrice(calculatedTotalPrice);
            planRepository.save(plan);
        }

        return PlanDetailResponseDTO.builder()
                .id(plan.getId().toString())
                .planName(plan.getName())
                .planStatus(plan.getStatus())
                .startDate(plan.getStartDate())
                .startLocation(plan.getStartLocation())
                .activityType(plan.getActivityType())
                .totalPrice(calculatedTotalPrice)
                .endDate(plan.getEndDate())
                .endLocation(plan.getEndLocation())
                .packageId(pkg.getId())
                .packageName(pkg.getPackageName())
                .packageStatus(pkg.getStatus())
                .activities(realActivities)
                .build();
    }

    @Override
    public PlanResponseDTO updatePlan(UUID planId, UpdatePlanRequestDTO request) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new NoSuchElementException("Plan not found with id: " + planId));
        Package pkg = plan.getPackageEntity();

        if (!canModifyPackage(pkg)) {
            throw new SecurityException("Anda tidak memiliki izin untuk mengubah Plan ini.");
        }
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya plan dari package berstatus 'Pending' yang dapat diubah.");
        }

        // Cek Ordered Activities
        var orderedActivities = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId);
        if (orderedActivities != null && !orderedActivities.isEmpty()) {
            throw new IllegalStateException("Plan tidak dapat diubah karena telah memiliki Ordered Activities.");
        }

        // Validasi Tanggal & Lokasi (sama seperti Create)
        if (!request.getEndDate().isAfter(request.getStartDate())) {
             throw new IllegalArgumentException("Plan end date must be after plan start date.");
        }
        if (request.getStartDate().isBefore(pkg.getStartDate()) || request.getEndDate().isAfter(pkg.getEndDate())) {
             throw new IllegalArgumentException("Plan date must be within package date range.");
        }
        if ("Accommodation".equalsIgnoreCase(plan.getActivityType())) {
            if (!request.getStartLocation().equals(request.getEndLocation())) {
                throw new IllegalArgumentException("Start location and end location must be the same for Accommodation.");
            }
        }

        plan.setName(request.getPlanName());
        plan.setStartDate(request.getStartDate());
        plan.setEndDate(request.getEndDate());
        plan.setStartLocation(request.getStartLocation());
        plan.setEndLocation(request.getEndLocation());

        planRepository.save(plan);
        return mapPlanToResponseDTO(plan);
    }

    @Override
    public void deletePlan(UUID planId) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new NoSuchElementException("Plan not found with id: " + planId));
        Package pkg = plan.getPackageEntity();

        if (!canModifyPackage(pkg)) {
            throw new SecurityException("Anda tidak memiliki izin untuk menghapus Plan ini.");
        }
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya plan dari package berstatus 'Pending' yang dapat dihapus.");
        }

        List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(planId);
        if (orders != null) {
            orders.forEach(o -> { o.setDeleted(true); orderedQuantityRepository.save(o); });
        }

        plan.setStatus("Deleted");
        plan.setPrice(0L);
        planRepository.save(plan);
    }

    private PlanResponseDTO mapPlanToResponseDTO(Plan plan) {
        return PlanResponseDTO.builder()
                .id(plan.getId().toString())
                .name(plan.getName())
                .activityType(plan.getActivityType())
                .price(plan.getPrice())
                .startDate(plan.getStartDate().toString())
                .endDate(plan.getEndDate().toString())
                .startLocation(plan.getStartLocation())
                .endLocation(plan.getEndLocation())
                .status(plan.getStatus())
                .build();
    }
}