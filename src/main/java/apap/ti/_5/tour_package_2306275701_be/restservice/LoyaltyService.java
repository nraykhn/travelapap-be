package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Coupon;
import apap.ti._5.tour_package_2306275701_be.model.LoyaltyPoints;
import apap.ti._5.tour_package_2306275701_be.model.PurchasedCoupon;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateCouponRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.PurchaseCouponRequestDTO;

import java.util.List;
import java.util.UUID;

public interface LoyaltyService {
    // Mengambil semua kupon yang tersedia
    List<Coupon> getAllCoupons();

    // Mengambil kupon yang sudah dibeli oleh customer tertentu
    List<PurchasedCoupon> getMyCoupons(String customerId);

    // Mengambil info poin customer (jika belum ada, akan dibuatkan 0)
    LoyaltyPoints getCustomerPoints(String customerId);

    // Admin: Membuat kupon baru
    Coupon createCoupon(CreateCouponRequestDTO request);

    // Admin: Update kupon
    Coupon updateCoupon(UUID id, CreateCouponRequestDTO request);

    // Customer: Membeli kupon (menukar poin)
    PurchasedCoupon purchaseCoupon(PurchaseCouponRequestDTO request);

    // Internal/System: Menambah poin ke customer
    void addPoints(String customerId, Integer points);

    // Internal/System: Menggunakan kupon saat checkout
    Integer useCoupon(String customerId, String code);
}