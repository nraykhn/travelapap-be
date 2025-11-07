package apap.ti._5.tour_package_2306275701_be.repository;

import apap.ti._5.tour_package_2306275701_be.model.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

/**
 * Repository interface untuk mengelola entitas {Plan} di database.
 * Menyediakan metode CRUD dasar dan query kustom.
 * Tipe ID untuk Plan adalah UUID.
 */
public interface PlanRepository extends JpaRepository<Plan, UUID> {
    
    // Query method: Menemukan semua entitas Plan
    // berdasarkan ID dari Package (PackageEntity) yang terkait.
    List<Plan> findByPackageEntityId(String packageId);
}