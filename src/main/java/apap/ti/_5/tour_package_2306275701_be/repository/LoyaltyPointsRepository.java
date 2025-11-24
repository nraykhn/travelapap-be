package apap.ti._5.tour_package_2306275701_be.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.tour_package_2306275701_be.model.LoyaltyPoints;

public interface LoyaltyPointsRepository extends JpaRepository<LoyaltyPoints, UUID> {
    Optional<LoyaltyPoints> findByCustomerId(String customerId);
}