package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data Transfer Object (DTO) untuk response yang merepresentasikan
 * detail lengkap dari sebuah {Plan}.
 * Ini mencakup informasi dari Plan itu sendiri, Package-nya,
 * dan daftar aktivitas yang telah dipesan (Ordered Activities).
 */
@Data // Mencakup @Getter, @Setter, @ToString, dll.
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlanDetailResponseDTO {
    private String id; // ID dari Plan
    private String planName; // Nama dari Plan
    private String planStatus; // Status Plan (misal: "Fulfilled", "Unfulfilled")
    private LocalDateTime startDate; // Waktu mulai Plan
    private String startLocation; // Lokasi awal Plan
    private String activityType; // Tipe aktivitas utama Plan (misal: "Flight")
    private Long totalPrice; // Total harga dari Plan (kalkulasi dari ordered activities)
    private LocalDateTime endDate; // Waktu selesai Plan
    private String endLocation; // Lokasi akhir Plan
    
    // Info package-nya untuk navigasi 
    private String packageId; // ID dari Package induk
    private String packageName; // Nama dari Package induk
    private String packageStatus; // Status dari Package induk
    
    // Daftar aktivitas yang telah dipesan di dalam Plan ini
    private List<OrderedActivityDTO> activities;
}