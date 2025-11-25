package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Merepresentasikan entitas Activity (Aktivitas) yang dipetakan ke tabel 'activity'.
 * Ini adalah komponen terjadwal dalam sebuah paket tur, seperti penerbangan,
 * akomodasi, atau sewa kendaraan.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "activity")
public class Activity {

    @Id
    private String id; // Primary Key untuk aktivitas

    // @Column(nullable = false)
    // private String userId;

    @Column(nullable = false)
    private String activityName; // Nama umum

    @Column(nullable = false)
    private String activityItem; // Item spesifik 

    @Column(nullable = false)
    private Integer capacity; // Kapasitas maksimum 

    @Column(nullable = false)
    private Long price; // Harga untuk aktivitas ini

    @Column(nullable = false)
    private String activityType; // Tipe (Contoh: Flight / Accommodation / Vehicle Rental)

    @Column(nullable = false)
    private LocalDateTime startDate; // Waktu mulai aktivitas (check-in, keberangkatan)

    @Column(nullable = false)
    private LocalDateTime endDate; // Waktu selesai aktivitas (check-out, kedatangan)

    @Column(nullable = false)
    private String startLocation; // Lokasi awal atau keberangkatan

    @Column(nullable = false)
    private String endLocation; // Lokasi akhir atau tujuan

    @Column(nullable = false)
    @Builder.Default 
    private Boolean isDeleted = false;
}