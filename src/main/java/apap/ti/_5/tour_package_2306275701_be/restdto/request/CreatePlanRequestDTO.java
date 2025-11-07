package apap.ti._5.tour_package_2306275701_be.restdto.request;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) untuk request (Create)
 * sebuah {Plan} baru.
 * Digunakan sebagai Body (Payload) saat menambahkan rencana ke paket.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePlanRequestDTO {

    @NotBlank(message = "Plan Name tidak boleh kosong")
    private String name; // Nama dari plan

    // Harga dikalkulasi nanti
    private Long price;

    @NotBlank(message = "Activity Type tidak boleh kosong")
    private String activityType; // Tipe: Flight, Accommodation, Vehicle Rental

    // Format JSON dan DateTime untuk parsing string tanggal
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @NotNull(message = "Start Date tidak boleh null")
    private LocalDateTime startDate; // Waktu mulai plan

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @NotNull(message = "End Date tidak boleh null") 
    private LocalDateTime endDate; // Waktu selesai plan

    @NotBlank(message = "Start Location tidak boleh kosong")
    private String startLocation; // Lokasi awal

    @NotBlank(message = "End Location tidak boleh kosong")
    private String endLocation; // Lokasi akhir/tujuan
}