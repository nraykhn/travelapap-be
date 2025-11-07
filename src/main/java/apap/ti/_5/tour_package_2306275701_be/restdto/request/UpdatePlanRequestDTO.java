package apap.ti._5.tour_package_2306275701_be.restdto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) untuk request (Update)
 * sebuah {Plan} yang sudah ada.
 * Berisi field-field yang diizinkan untuk diubah (nama, tanggal, lokasi).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdatePlanRequestDTO {

    // Nama field 'planName' digunakan di DTO,
    // meskipun di model 'name'.
    private String planName; 

    // Format JSON dan DateTime untuk parsing string tanggal
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate; // Waktu mulai baru

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate; // Waktu selesai baru

    private String startLocation; // Lokasi awal baru

    private String endLocation; // Lokasi akhir baru
}