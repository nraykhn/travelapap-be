package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtAuthenticationHelper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private final ActivityRepository activityRepository;
    private final OrderedQuantityRepository orderedQuantityRepository;
    private final JwtAuthenticationHelper jwtAuthenticationHelper;

    // ================= HELPER METHODS (VALIDASI & RBAC) =================

    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return jwtAuthenticationHelper.getUserId(auth);
    }

    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return jwtAuthenticationHelper.getRole(auth);
    }

    /**
     * RBAC CREATE: Validasi Role vs Tipe Activity sesuai Backlog
     */
    private void validateVendorTypeAccess(String role, String activityType) {
        // Superadmin & Tour Package Vendor boleh buat semua
        if ("Superadmin".equalsIgnoreCase(role) || "Tour Package Vendor".equalsIgnoreCase(role)) {
            return; 
        }

        // Logic Backlog: Vendor spesifik hanya boleh buat tipe spesifik
        if ("Flight Airline".equalsIgnoreCase(role) && !"Flight".equalsIgnoreCase(activityType)) {
            throw new SecurityException("Vendor Flight hanya dapat membuat activity bertipe Flight.");
        }

        if ("Accomodation Owner".equalsIgnoreCase(role) && !"Accommodation".equalsIgnoreCase(activityType)) {
            throw new SecurityException("Vendor Accommodation hanya dapat membuat activity bertipe Accommodation.");
        }

        if ("Rental Vendor".equalsIgnoreCase(role) && !"Vehicle Rental".equalsIgnoreCase(activityType)) {
            throw new SecurityException("Vendor Rental hanya dapat membuat activity bertipe Vehicle Rental.");
        }
        
        // Block role lain (Customer)
        if ("Customer".equalsIgnoreCase(role)) {
            throw new SecurityException("Customer tidak memiliki akses untuk membuat activity.");
        }
    }

    /**
     * RBAC UPDATE/DELETE: Validasi Kepemilikan (Ownership)
     */
    private void validateOwnership(Activity activity) {
        String currentRole = getCurrentUserRole();
        
        // Superadmin boleh bypass (opsional), tapi Backlog bilang "Vendor hanya..."
        if ("Superadmin".equalsIgnoreCase(currentRole)) return;

        String currentUserId = getCurrentUserId();
        // Cek apakah userId activity sama dengan userId yang sedang login
        if (!activity.getUserId().equals(currentUserId)) {
            throw new SecurityException("Anda hanya dapat mengubah/menghapus activity yang Anda buat sendiri.");
        }
    }

    // ================= LOGIC UTAMA =================

    @Override
    public List<ActivityResponseDTO> getAllActivities(Boolean isDeleted, String activityType, String search, 
                                                      String startLocation, String endLocation,
                                                      LocalDateTime startDate, LocalDateTime endDate) {
        String currentRole = getCurrentUserRole();
        String currentUserId = getCurrentUserId();

        if (Boolean.TRUE.equals(isDeleted)) {
            if ("Customer".equalsIgnoreCase(currentRole)) {
                throw new SecurityException("Anda tidak memiliki akses untuk melihat activity yang sudah dihapus.");
            }
        }
        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            // 1. Filter isDeleted (Default FALSE)
            if (isDeleted != null) {
                predicates.add(cb.equal(root.get("isDeleted"), isDeleted));

                // Jika user meminta data yang DIHAPUS (TRUE), filter berdasarkan Tipe Role Vendor
                if (isDeleted) {
                    if ("Flight Airline".equalsIgnoreCase(currentRole)) {
                        // Vendor Airline cuma bisa lihat sampah tipe Flight
                        predicates.add(cb.equal(root.get("activityType"), "Flight"));
                    } 
                    else if ("Accomodation Owner".equalsIgnoreCase(currentRole)) {
                        // Vendor Hotel cuma bisa lihat sampah tipe Accommodation
                        predicates.add(cb.equal(root.get("activityType"), "Accommodation"));
                    } 
                    else if ("Rental Vendor".equalsIgnoreCase(currentRole)) {
                        // Vendor Rental cuma bisa lihat sampah tipe Vehicle Rental
                        predicates.add(cb.equal(root.get("activityType"), "Vehicle Rental"));
                    }
                    // Superadmin & Tour Package Vendor tidak kena filter ini (bisa lihat semua tipe sampah)
                }
            } else {
                // Default (null atau false): Tampilkan yang AKTIF saja
                predicates.add(cb.equal(root.get("isDeleted"), false));
            }

            // 2. Filter Tipe
            if (activityType != null && !activityType.isEmpty()) {
                predicates.add(cb.equal(root.get("activityType"), activityType));
            }

            // 3. Search (Name OR Item) - Case Insensitive
            if (search != null && !search.isEmpty()) {
                String searchPattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("activityName")), searchPattern),
                        cb.like(cb.lower(root.get("activityItem")), searchPattern)
                ));
            }
            
            // 4. Filter Lokasi
            if (startLocation != null && !startLocation.isEmpty()) {
                 predicates.add(cb.equal(root.get("startLocation"), startLocation));
            }
            if (endLocation != null && !endLocation.isEmpty()) {
                 predicates.add(cb.equal(root.get("endLocation"), endLocation));
            }

            // 5. Filter Tanggal
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("endDate"), endDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // Sorting: startDate ASC
        return activityRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "startDate"))
                .stream()
                .map(ActivityResponseDTO::fromEntity)
                .toList();
    }

    @Override
    public ActivityResponseDTO getActivityById(String id) {
        
        // 1. Validasi RBAC: Hanya Superadmin & Tour Package Vendor
        // (Sesuai request kamu sebelumnya bahwa hanya mereka yang boleh lihat detail)
        // String currentRole = getCurrentUserRole();
        // if (!"Superadmin".equalsIgnoreCase(currentRole) && !"Tour Package Vendor".equalsIgnoreCase(currentRole)) {
        //     throw new SecurityException("Anda tidak memiliki akses untuk melihat detail activity.");
        // }
        // 2. Ambil Data
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Activity not found"));
        
        // 3. Validasi Status: Hanya activity aktif yang boleh dilihat detailnya
        // (Sesuai backlog: "Hanya activity dengan isDeleted = FALSE yang dapat ditampilkan detailnya")
        if (activity.getIsDeleted()) {
             throw new NoSuchElementException("Activity has been deleted.");
        }
        
        return ActivityResponseDTO.fromEntity(activity);
    }

    @Override
    public ActivityResponseDTO createActivity(CreateActivityRequestDTO request) {
        // 1. Validasi Input Dasar
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }
        if (request.getCapacity() == null || request.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }
        if (request.getPrice() == null || request.getPrice() <= 0) {
            throw new IllegalArgumentException("Price must be greater than 0");
        }
        // Validasi: Tidak boleh masa lalu
        if (request.getStartDate().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }

        if (request.getStartLocation() == null || request.getEndLocation() == null) {
            throw new IllegalArgumentException("Location cannot be null");
        }

        if ("Accommodation".equalsIgnoreCase(request.getActivityType())) {
            if (!request.getStartLocation().equalsIgnoreCase(request.getEndLocation())) {
                throw new IllegalArgumentException("For Accommodation, Start Location and End Location must be the SAME.");
            }
        }

        // 2. Validasi RBAC (Vendor Type)
        String currentRole = getCurrentUserRole();
        validateVendorTypeAccess(currentRole, request.getActivityType());

        // 3. ID Generator: ACT-{YYYYMMDD}-{XXX}
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "ACT-" + dateStr + "-";
        String lastId = activityRepository.findLastIdByPrefix(prefix);
        
        int nextNumber = 1;
        if (lastId != null) {
            try {
                String numberPart = lastId.substring(lastId.length() - 3);
                nextNumber = Integer.parseInt(numberPart) + 1;
            } catch (NumberFormatException e) { nextNumber = 1; }
        }
        String newId = prefix + String.format("%03d", nextNumber);

        // 4. Set User ID Pembuat (untuk kepemilikan)
        String currentUserId = getCurrentUserId();

        Activity activity = Activity.builder()
                .id(newId)
                .userId(currentUserId) // Simpan ID pembuat
                .activityName(request.getActivityName())
                .activityItem(request.getActivityItem())
                .capacity(request.getCapacity())
                .price(request.getPrice())
                .activityType(request.getActivityType())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .startLocation(request.getStartLocation())
                .endLocation(request.getEndLocation())
                .isDeleted(false)
                .build();

        activityRepository.save(activity);
        return ActivityResponseDTO.fromEntity(activity);
    }

    @Override
    public ActivityResponseDTO updateActivity(String id, UpdateActivityRequestDTO request) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Activity not found"));

        // Validasi: Hanya activity aktif
        if (activity.getIsDeleted()) {
            throw new IllegalStateException("Cannot update inactive/deleted activity.");
        }

        // 1. Validasi Kepemilikan (Vendor hanya edit punya sendiri)
        validateOwnership(activity);

        // 2. Validasi Bisnis: Cek apakah sudah ada order
        // Menggunakan repo OQ: existsByActivityIdAndIsDeletedFalse
        boolean isUsedInOrders = orderedQuantityRepository.existsByActivityIdAndIsDeletedFalse(id);
        if (isUsedInOrders) {
            throw new IllegalStateException("Cannot update activity because it is already booked/ordered.");
        }

        // 3. Validasi Input Update
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Dates cannot be null");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }
        if (request.getCapacity() <= 0 || request.getPrice() <= 0) {
            throw new IllegalArgumentException("Capacity and Price must be greater than 0");
        }
        if (request.getStartDate().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }

        // 4. Update Fields (Kecuali activityType, ID, userId)
        activity.setActivityName(request.getActivityName());
        activity.setActivityItem(request.getActivityItem());
        activity.setCapacity(request.getCapacity());
        activity.setPrice(request.getPrice());
        activity.setStartDate(request.getStartDate());
        activity.setEndDate(request.getEndDate());
        activity.setStartLocation(request.getStartLocation());
        activity.setEndLocation(request.getEndLocation());

        activityRepository.save(activity);
        return ActivityResponseDTO.fromEntity(activity);
    }

    @Override
    public void deleteActivity(String id) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Activity not found"));

        if (activity.getIsDeleted()) {
             throw new NoSuchElementException("Activity already deleted.");
        }

        // 1. Validasi Kepemilikan (Vendor hanya hapus punya sendiri)
        validateOwnership(activity);

        // 2. Validasi Bisnis: Cek order yang BELUM Fulfilled
        // Menggunakan repo OQ: existsByActivityIdAndUnfulfilledPlan
        boolean hasUnfulfilledOrders = orderedQuantityRepository.existsByActivityIdAndUnfulfilledPlan(id);
        
        if (hasUnfulfilledOrders) {
            throw new IllegalStateException("Cannot delete activity. It is linked to active (unfulfilled) orders.");
        }

        // 3. Soft Delete
        activity.setIsDeleted(true);
        activityRepository.save(activity);
    }
}