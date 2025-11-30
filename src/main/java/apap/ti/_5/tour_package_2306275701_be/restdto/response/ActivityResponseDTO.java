package apap.ti._5.tour_package_2306275701_be.restdto.response;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) untuk response data
 * sebuah {Activity}.
 * Digunakan untuk mengirim data Activity ke client.
 * Anotasi @Data mencakup @Getter, @Setter, @ToString, @EqualsAndHashCode.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityResponseDTO {
    private String id; // ID Activity
    private String userId;
    private String activityName; // Nama umum Activity
    private String activityItem; // Item spesifik Activity
    private Integer capacity; // Kapasitas Activity
    private Long price; // Harga Activity
    private String activityType; // Tipe Activity
    private LocalDateTime startDate; // Waktu mulai
    private LocalDateTime endDate; // Waktu selesai
    private String startLocation; // Lokasi awal
    private String endLocation; // Lokasi akhir

    // Mapper untuk mengubah entitas Activity menjadi ActivityResponseDTO
    public static ActivityResponseDTO fromEntity(Activity activity) {
        return ActivityResponseDTO.builder()
                .id(activity.getId())
                .userId(activity.getUserId())
                .activityName(activity.getActivityName())
                .activityItem(activity.getActivityItem())
                .capacity(activity.getCapacity())
                .price(activity.getPrice())
                .activityType(activity.getActivityType())
                .startDate(activity.getStartDate())
                .endDate(activity.getEndDate())
                .startLocation(activity.getStartLocation())
                .endLocation(activity.getEndLocation())
                .build();
    }
}