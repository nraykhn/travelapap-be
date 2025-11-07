package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.*;
import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) untuk *response* data sebuah {Package}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackageResponseDTO {
    private String id; // ID Paket
    private String userId; // ID Pengguna
    private String packageName; // Nama Paket
    private Integer quota; // Kuota Paket
    private Long price; // Harga Paket
    private String status; // Status Paket
    private LocalDateTime startDate; // Waktu mulai
    private LocalDateTime endDate; // Waktu selesai
}