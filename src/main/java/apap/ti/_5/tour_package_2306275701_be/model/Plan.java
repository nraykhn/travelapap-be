package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Merepresentasikan entitas Plan (Rencana) yang dipetakan ke tabel 'plan'.
 * Sebuah Plan adalah bagian dari 'Package'
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "plan")
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id; // Primary Key

    // Relasi Many-to-One: Banyak Rencana (Plan) dimiliki oleh satu Paket (Package)
    // 'package_id' adalah kolom Foreign Key di tabel 'plan'.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "package_id", referencedColumnName = "id", nullable = false)
    private Package packageEntity; // Merujuk ke entitas Package terkait

    @Column(nullable = false)
    private String name; // Nama dari plan

    @Column(nullable = false)
    private Long price; // Harga yang terkait dengan plan (dari Ordered Activity)

    @Column(nullable = false)
    private String activityType; // Tipe aktivitas plan(Flight / Accommodation / Vehicle Rental)

    @Column(nullable = false)
    private String status; // Status plan (Fulfilled / Unfulfilled)

    @Column(nullable = false)
    private LocalDateTime startDate; // Waktu mulai plan

    @Column(nullable = false)
    private LocalDateTime endDate; // Waktu selesai plan

    @Column(nullable = false)
    private String startLocation; // Lokasi awal plan

    @Column(nullable = false)
    private String endLocation; // Lokasi akhir atau tujuan plan
}