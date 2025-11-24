package apap.ti._5.tour_package_2306275701_be.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.tour_package_2306275701_be.model.PurchasedCoupon;

public interface PurchasedCouponRepository extends JpaRepository<PurchasedCoupon, UUID> {
    List<PurchasedCoupon> findByCustomerId(String customerId);
    Optional<PurchasedCoupon> findByCodeAndCustomerId(String code, String customerId);
    long count(); // Untuk menghitung total purchased coupon (keperluan generate code)
}
