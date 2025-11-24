package apap.ti._5.tour_package_2306275701_be.repository;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface untuk mengelola entitas {Activity} di database.
 * Menyediakan metode CRUD dasar dan query kustom melalui JpaRepository.
 * Tipe Primary Key untuk Activity adalah String.
 */
@Repository
// JpaRepository<Activity, String> -> Tipe Entitas adalah Activity, Tipe ID adalah String
public interface ActivityRepository extends JpaRepository<Activity, String>, JpaSpecificationExecutor<Activity>{

    /**
     * Mencari aktivitas yang tersedia berdasarkan kriteria yang cocok dengan sebuah Plan.
     * Kriteria mencakup tipe, rentang waktu, lokasi, dan kapasitas yang masih ada.
     */
    @Query("SELECT a FROM Activity a WHERE a.activityType = :activityType " +
           "AND a.startDate >= :planStartDate " +
           "AND a.endDate <= :planEndDate " +
           "AND a.startLocation = :planStartLocation " +
           "AND a.endLocation = :planEndLocation " +
           "AND a.capacity > 0")
    List<Activity> findAvailableActivities(
            @Param("activityType") String activityType,
            @Param("planStartDate") LocalDateTime planStartDate,
            @Param("planEndDate") LocalDateTime planEndDate,
            @Param("planStartLocation") String planStartLocation,
            @Param("planEndLocation") String planEndLocation
    );

    // Query method untuk DataSeeder: Menemukan 1 Activity teratas (Top)
    // yang ID-nya dimulai dengan 'prefix' dan diurutkan berdasarkan ID secara descending.
    // Berguna untuk mendapatkan ID terakhir yang dibuat dengan format tertentu.
    Activity findTopByIdStartingWithOrderByIdDesc(String prefix);

    // Mencari ID terakhir berdasarkan prefix tanggal (ACT-YYYYMMDD-)
    @Query("SELECT a.id FROM Activity a WHERE a.id LIKE CONCAT(:prefix, '%') ORDER BY a.id DESC LIMIT 1")
    String findLastIdByPrefix(@Param("prefix") String prefix);
}