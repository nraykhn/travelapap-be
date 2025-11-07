package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.*;
import java.util.List;

/**
 * Data Transfer Object (DTO) untuk response yang merepresentasikan
 * detail lengkap dari sebuah {Package}.
 * Ini mencakup daftar 'Plan' yang terkait dengan package.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackageDetailResponseDTO {
    private String id; // ID Paket
    private String packageName; // Nama Paket
    private String userId; // ID Pengguna yang membuat
    private Integer quota; // Kuota total paket
    private Long price; // Harga total paket
    private String status; // Status paket (PENDING, PROCESSED.)
    private String startDate; // Tanggal mulai
    private String endDate; // Tanggal selesai 
    private List<PlanResponseDTO> plans; // Daftar rencana (Plan) di dalam paket ini
}