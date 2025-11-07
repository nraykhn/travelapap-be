package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Merepresentasikan entitas Package (Paket) yang dipetakan ke tabel 'package'.
 * Ini adalah entitas utama yang menampung beberapa 'Plan' (Rencana Perjalanan)
 * dan detail keseluruhan dari sebuah paket tur.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "package")
public class Package {

    @Id
    private String id; // Primary Key untuk paket

    @Column(nullable = false)
    private String userId; // ID dari pengguna (User) yang membuat paket ini (misal: PACK-user001-001)

    @Column(nullable = false)
    private String packageName; // Nama dari paket tur

    @Column(nullable = false)
    private Integer quota; // Jumlah kuota total yang tersedia untuk paket ini

    @Column(nullable = false)
    private Long price; // Harga keseluruhan dari paket

    @Column(nullable = false)
    private String status; // Status paket (misal: PENDING, PROCCESSED)

    @Column(nullable = false)
    private LocalDateTime startDate; // Tanggal dimulainya paket

    @Column(nullable = false)
    private LocalDateTime endDate; // Tanggal berakhirnya paket

    // Relasi One-to-Many: Satu Paket memiliki banyak Rencana (Plan)
    // 'mappedBy' merujuk ke nama field di kelas Plan yang memegang relasi ini.
    // 'cascade = CascadeType.ALL' berarti operasi (save, delete) akan di-cascade ke 'plans'.
    @OneToMany(mappedBy = "packageEntity", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Plan> plans;
}