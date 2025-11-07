package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Merepresentasikan entitas OrderedQuantity yang dipetakan ke tabel 'ordered_quantity'.
 * Kelas ini berfungsi sebagai catatan kuantitas
 * yang dipesan untuk aktivitas tertentu dalam sebuah rencana (Plan).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "ordered_quantity")
public class OrderedQuantity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id; // Primary Key

    @Column(nullable = false)
    private UUID planId; // Foreign Key yang merujuk ke Plan

    @Column(nullable = false)
    private String activityId; // Foreign Key yang merujuk ke Activity

    @Column(nullable = false)
    private Integer orderedQuota; // Jumlah kuota yang dipesan untuk aktivitas ini

    @Column(nullable = false)
    private Integer quota; // Kapasitas total dari aktivitas 

    @Column(nullable = false)
    private Long price; // Harga aktivitas saat dipesan

    @Column(nullable = false)
    private LocalDateTime startDate; // Waktu mulai aktivitas 

    @Column(nullable = false)
    private LocalDateTime endDate; // Waktu selesai aktivitas 

    @Column(nullable = false)
    @Builder.Default // Memberikan nilai default 'false' saat menggunakan Builder
    private boolean isDeleted = false; // Flag untuk soft delete
}