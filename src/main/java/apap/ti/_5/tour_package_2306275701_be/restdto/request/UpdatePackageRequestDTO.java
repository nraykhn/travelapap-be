package apap.ti._5.tour_package_2306275701_be.restdto.request;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.FutureOrPresent;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) untuk request (Update)
 * sebuah {Package} yang sudah ada.
 * Berisi field-field yang diizinkan untuk diubah (nama, kuota, tanggal).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdatePackageRequestDTO {

    private String packageName; // Nama baru untuk paket

    private Integer quota; // Jumlah kuota baru untuk paket

    // Format JSON dan DateTime untuk parsing string tanggal
    @FutureOrPresent(message = "Start Date harus di masa depan") // Validasi startDate >= Now
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate; // Tanggal mulai baru

    @FutureOrPresent(message = "End Date harus di masa depan") // Opsional: End date juga biasanya masa depan
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate; // Tanggal selesai baru
}