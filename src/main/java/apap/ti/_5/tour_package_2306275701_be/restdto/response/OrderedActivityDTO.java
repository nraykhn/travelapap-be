package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Data Transfer Object (DTO) untuk response yang merepresentasikan
 * detail sebuah aktivitas yang telah dipesan (Ordered Activity)
 * dalam sebuah {PlanDetailResponseDTO}.
 * Ini menggabungkan data dari OrderedQuantity dan Activity.
 */
@Data // Mencakup @Getter, @Setter, @ToString, dll.
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderedActivityDTO {
    private UUID orderedQuantityId; // ID unik dari entitas OrderedQuantity
    private String activityName; // Nama dari aktivitas (dari entitas Activity)
    private String activityId; // ID dari aktivitas (dari entitas Activity)
    private LocalDateTime startDate; // Waktu mulai aktivitas
    private LocalDateTime endDate; // Waktu selesai aktivitas
    private Long price; // Harga per unit aktivitas
    private Integer quota; // Kapasitas total aktivitas (snapshot)
    private Integer orderedQuota; // Jumlah kuota yang dipesan
    private Long total; // Total harga (price * orderedQuota)
}