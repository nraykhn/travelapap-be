package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.*;
import apap.ti._5.tour_package_2306275701_be.repository.*;
import apap.ti._5.tour_package_2306275701_be.restdto.request.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class LoyaltyServiceImpl implements LoyaltyService {

    private final CouponRepository couponRepository;
    private final LoyaltyPointsRepository pointsRepository;
    private final PurchasedCouponRepository purchasedCouponRepository;

    @Override
    public List<Coupon> getAllCoupons() {
        return couponRepository.findAll();
    }

    @Override
    public List<PurchasedCoupon> getMyCoupons(String customerId) {
        return purchasedCouponRepository.findByCustomerId(customerId);
    }

    @Override
    public LoyaltyPoints getCustomerPoints(String customerId) {
        return pointsRepository.findByCustomerId(customerId)
                .orElseGet(() -> {
                    // Jika belum ada record, buat baru dengan 0 poin
                    LoyaltyPoints newPoints = LoyaltyPoints.builder()
                            .customerId(customerId)
                            .points(0)
                            .build();
                    return pointsRepository.save(newPoints);
                });
    }

    @Override
    public Coupon createCoupon(CreateCouponRequestDTO request) {
        Coupon coupon = Coupon.builder()
                .name(request.getName())
                .description(request.getDescription())
                .points(request.getPoints())
                .percentOff(request.getPercentOff())
                .build();
        return couponRepository.save(coupon);
    }

    @Override
    public Coupon updateCoupon(UUID id, CreateCouponRequestDTO request) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Coupon not found"));
        coupon.setName(request.getName());
        coupon.setDescription(request.getDescription());
        coupon.setPoints(request.getPoints());
        coupon.setPercentOff(request.getPercentOff());
        return couponRepository.save(coupon);
    }

    @Override
    public PurchasedCoupon purchaseCoupon(PurchaseCouponRequestDTO request) {
        // 1. Validasi Data
        Coupon coupon = couponRepository.findById(request.getCouponId())
                .orElseThrow(() -> new RuntimeException("Coupon not found"));
        
        LoyaltyPoints customerPoints = getCustomerPoints(request.getCustomerId());

        // 2. Validasi Poin Cukup
        if (customerPoints.getPoints() < coupon.getPoints()) {
            throw new IllegalStateException("Poin tidak mencukupi.");
        }

        // 3. Kurangi Poin
        customerPoints.setPoints(customerPoints.getPoints() - coupon.getPoints());
        pointsRepository.save(customerPoints);

        // 4. Generate Code: [5char_coupon]-[5char_customer]-[count]
        // Mocking nama customer karena Profile Service belum terintegrasi penuh
        String couponNamePart = coupon.getName().replaceAll("\\s+", "").substring(0, Math.min(coupon.getName().length(), 5)).toUpperCase();
        String customerNamePart = request.getCustomerId().substring(0, 5).toUpperCase(); // Pakai ID dulu sementara
        long count = purchasedCouponRepository.count() + 1;
        String uniqueCode = String.format("%s-%s-%d", couponNamePart, customerNamePart, count);

        // 5. Simpan Purchased Coupon
        PurchasedCoupon purchased = PurchasedCoupon.builder()
                .code(uniqueCode)
                .customerId(request.getCustomerId())
                .coupon(coupon)
                .purchasedDate(LocalDateTime.now())
                .build();

        return purchasedCouponRepository.save(purchased);
    }

    @Override
    public void addPoints(String customerId, Integer points) {
        LoyaltyPoints lp = getCustomerPoints(customerId);
        lp.setPoints(lp.getPoints() + points);
        pointsRepository.save(lp);
    }

    @Override
    public Integer useCoupon(String customerId, String code) {
        PurchasedCoupon pc = purchasedCouponRepository.findByCodeAndCustomerId(code, customerId)
                .orElse(null);

        // Validasi: Ada, Punya Customer, Belum Dipakai
        if (pc == null || pc.getUsedDate() != null) {
            return 0; // Invalid atau sudah dipakai
        }

        // Update status jadi terpakai
        pc.setUsedDate(LocalDateTime.now());
        purchasedCouponRepository.save(pc);

        return pc.getCoupon().getPercentOff();
    }
}