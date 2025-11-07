package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.*;

/**
 * Data Transfer Object (DTO) untuk response data sebuah {Plan}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlanResponseDTO {
    private String id; // ID Plan
    private String name; // Nama Plan
    private String activityType; // Tipe aktivitas (Flight, Accommodation, dll)
    private Long price; // Harga Plan
    private String startDate; // Waktu mulai
    private String endDate; // Waktu selesai 
    private String startLocation; // Lokasi awal
    private String endLocation; // Lokasi akhir
    private String status; // Status Plan (Fulfilled, Unfulfilled)
}