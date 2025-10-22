package apap.ti._5.tour_package_2306275701_be.repository;

import apap.ti._5.tour_package_2306275701_be.model.Package;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface PackageRepository extends JpaRepository<Package, UUID> {
}
