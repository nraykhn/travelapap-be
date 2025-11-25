package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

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

    @Override
    public List<ActivityResponseDTO> getAllActivities(Boolean isDeleted, String activityType, String search, 
                                                      String startLocation, String endLocation,
                                                      LocalDateTime startDate, LocalDateTime endDate) { 
        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Filter isDeleted (Default FALSE jika null)
            if (isDeleted != null) {
                predicates.add(cb.equal(root.get("isDeleted"), isDeleted));
            } else {
                predicates.add(cb.equal(root.get("isDeleted"), false));
            }

            // Filter Activity Type
            if (activityType != null && !activityType.isEmpty()) {
                predicates.add(cb.equal(root.get("activityType"), activityType));
            }

            // Search (Name OR Item) Case Insensitive
            if (search != null && !search.isEmpty()) {
                String searchPattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("activityName")), searchPattern),
                        cb.like(cb.lower(root.get("activityItem")), searchPattern)
                ));
            }
            
            // Filter Location
            if (startLocation != null && !startLocation.isEmpty()) {
                 predicates.add(cb.equal(root.get("startLocation"), startLocation));
            }
            if (endLocation != null && !endLocation.isEmpty()) {
                 predicates.add(cb.equal(root.get("endLocation"), endLocation));
            }

            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startDate"), startDate));
            }

            // Mencari activity yang selesai SEBELUM atau PADA endDate yang dipilih
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("endDate"), endDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // Sorting Default startDate ASC
        return activityRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "startDate"))
                .stream()
                .map(ActivityResponseDTO::fromEntity)
                .toList();
    }

    @Override
    public ActivityResponseDTO getActivityById(String id) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Activity not found"));
        
        // Hanya tampilkan jika tidak deleted
        if (activity.getIsDeleted()) {
             throw new NoSuchElementException("Activity not found (deleted)");
        }
        return ActivityResponseDTO.fromEntity(activity);
    }

    @Override
    public ActivityResponseDTO createActivity(CreateActivityRequestDTO request) {
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }

        // Validasi Tanggal
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }

        if (request.getCapacity() == null || request.getCapacity()  <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }
        if (request.getPrice() == null || request.getPrice()  <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }
        if (request.getStartDate().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }

        // Generate ID: ACT-{YYYYMMDD}-{XXX}
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "ACT-" + dateStr + "-";
        String lastId = activityRepository.findLastIdByPrefix(prefix);
        
        int nextNumber = 1;
        if (lastId != null) {
            String numberPart = lastId.substring(lastId.length() - 3);
            nextNumber = Integer.parseInt(numberPart) + 1;
        }
        String newId = prefix + String.format("%03d", nextNumber);

        Activity activity = Activity.builder()
                .id(newId)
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

        if (activity.getIsDeleted()) {
            throw new IllegalStateException("Cannot update inactive activity.");
        }

        // Validasi: Tidak dapat mengubah activity yang sudah memiliki orderedActivities
        boolean hasOrders = orderedQuantityRepository.existsByActivityIdAndIsDeletedFalse(id);
        if (hasOrders) {
            throw new IllegalStateException("Cannot update activity that has existing orders.");
        }

        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }

        // Validasi Tanggal
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }

        if (request.getCapacity() == null || request.getCapacity()  <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }
        if (request.getPrice() == null || request.getPrice()  <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }
        if (request.getStartDate().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        // Update fields (Type cannot be changed)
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

        // Validasi: Cek koneksi dengan OrderedActivities yg belum Fulfilled
        boolean hasUnfulfilledOrders = orderedQuantityRepository.existsByActivityIdAndUnfulfilledPlan(id);
        if (hasUnfulfilledOrders) {
            throw new IllegalStateException("Cannot delete activity with unfulfilled orders.");
        }

        activity.setIsDeleted(true);
        activityRepository.save(activity);
    }
}