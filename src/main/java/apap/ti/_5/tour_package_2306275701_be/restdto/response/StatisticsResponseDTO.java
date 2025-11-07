package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object (DTO) untuk response data statistik.
 * Digunakan untuk menghitung total pendapatan
 * yang dikelompokkan berdasarkan tipe aktivitas.
 */
@Data // Mencakup @Getter, @Setter, @ToString, dll.
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsResponseDTO {
    private String activityType; // Tipe aktivitas (misal: "Flight", "Accommodation")
    private Long totalRevenue; // Total pendapatan yang dihitung untuk tipe tersebut
}