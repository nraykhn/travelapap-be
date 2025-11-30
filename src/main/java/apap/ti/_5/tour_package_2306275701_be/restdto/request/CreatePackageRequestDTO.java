package apap.ti._5.tour_package_2306275701_be.restdto.request;

import lombok.*;
import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Data Transfer Object (DTO) untuk request *membuat* (Create)
 * sebuah {@link apap.ti._5.tour_package_2306275701_be.model.Package} baru.
 * Digunakan sebagai Body (Payload) saat membuat paket.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePackageRequestDTO {

    private String packageName; // Nama dari paket yang akan dibuat

    // private String userId; // ID pengguna yang membuat paket

    private Integer quota; // Jumlah kuota total untuk paket

    // @NotNull(message = "Price tidak boleh null")
    // @Min(value = 0, message = "Price tidak boleh negatif") // Validasi harga minimal 0
    // private Long price; // Harga paket

    // Format JSON dan DateTime untuk parsing string tanggal (Contoh: "2025-11-07T10:30")
    @NotNull(message = "Start Date tidak boleh kosong")
    @FutureOrPresent(message = "Start Date harus hari ini atau di masa depan") // Validasi startDate >= Now
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate; // Tanggal mulai paket

    @NotNull(message = "End Date tidak boleh kosong")
    @FutureOrPresent(message = "End Date harus di masa depan") // Opsional: End date juga biasanya masa depan
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate; // Tanggal selesai paket
}