package apap.ti._5.tour_package_2306275701_be.repository;

import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository interface untuk mengelola entitas {OrderedQuantity} di database.
 * Menyediakan metode CRUD dasar serta query kustom untuk soft delete
 * dan kalkulasi statistik pendapatan. Tipe ID adalah UUID.
 */
@Repository
public interface OrderedQuantityRepository extends JpaRepository<OrderedQuantity, UUID> {

    // Mencari semua OrderedQuantity yang aktif berdasarkan planId
    List<OrderedQuantity> findByPlanIdAndIsDeletedFalse(UUID planId);
    
    // Mencari semua OrderedQuantity (termasuk yang di-soft delete) berdasarkan planId
    List<OrderedQuantity> findByPlanId(UUID planId);

    // 1. Query untuk statistik ALL TIME (Semua Waktu)
    // Menghitung total pendapatan (harga * kuota) dikelompokkan berdasarkan tipe aktivitas.
    // Hasilnya ditampilkan ke StatisticsResponseDTO.
    @Query("SELECT new apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO(a.activityType, SUM(o.price * o.orderedQuota)) " +
           "FROM OrderedQuantity o JOIN Activity a ON o.activityId = a.id " +
           "WHERE o.isDeleted = false " +
           "GROUP BY a.activityType")
    List<StatisticsResponseDTO> findRevenueGroupedByType();

    // 2. Query untuk statistik per BULAN dan TAHUN
    // Sama seperti di atas, namun difilter berdasarkan bulan dan tahun spesifik.
    @Query("SELECT new apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO(a.activityType, SUM(o.price * o.orderedQuota)) " +
           "FROM OrderedQuantity o JOIN Activity a ON o.activityId = a.id " +
           "WHERE o.isDeleted = false " +
           "AND EXTRACT(YEAR FROM o.startDate) = :year " + // Menggunakan EXTRACT untuk mengambil TAHUN
           "AND EXTRACT(MONTH FROM o.startDate) = :month " + // Menggunakan EXTRACT untuk mengambil BULAN
           "GROUP BY a.activityType")
    List<StatisticsResponseDTO> findRevenueGroupedByTypeAndMonth(
            @Param("month") int month,
            @Param("year") int year
    );

    // 3. Query HANYA untuk TAHUN
    // Sama seperti di atas, namun difilter hanya berdasarkan tahun.
    @Query("SELECT new apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO(a.activityType, SUM(o.price * o.orderedQuota)) " +
           "FROM OrderedQuantity o JOIN Activity a ON o.activityId = a.id " +
           "WHERE o.isDeleted = false " +
           "AND EXTRACT(YEAR FROM o.startDate) = :year " + // Filter hanya berdasarkan TAHUN
           "GROUP BY a.activityType")
    List<StatisticsResponseDTO> findRevenueByYear(@Param("year") Integer year);
}