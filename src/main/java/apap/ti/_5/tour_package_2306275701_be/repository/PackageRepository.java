package apap.ti._5.tour_package_2306275701_be.repository;

import apap.ti._5.tour_package_2306275701_be.model.Package;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository interface untuk mengelola entitas {@link Package} di database.
 * Menyediakan metode CRUD dasar dan query kustom untuk menemukan paket
 * berdasarkan ID pengguna. Tipe ID adalah String.
 */
public interface PackageRepository extends JpaRepository<Package, String> {
    
    // Query method: Menemukan semua Package berdasarkan userId
    List<Package> findByUserId(String userId);

    // Query kustom: Menemukan ID (String) dari Package terakhir
    // yang dibuat oleh user tertentu, diurutkan descending dan diambil 1.
    @Query("SELECT p.id FROM Package p WHERE p.userId = :userId ORDER BY p.id DESC LIMIT 1")
    String findLastIdByUserId(String userId);

    @Query("SELECT p.id FROM Package p WHERE p.id LIKE CONCAT(:prefix, '%') ORDER BY p.id DESC LIMIT 1")
    String findLastIdByPrefix(@Param("prefix") String prefix);
}