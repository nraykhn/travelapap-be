package apap.ti._5.tour_package_2306275701_be.repository;

import apap.ti._5.tour_package_2306275701_be.model.Package;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PackageRepository extends JpaRepository<Package, String> {
    List<Package> findByUserId(String userId);
    @Query("SELECT p.id FROM Package p WHERE p.userId = :userId ORDER BY p.id DESC LIMIT 1")
 	String findLastIdByUserId(String userId);
}
