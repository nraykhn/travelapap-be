package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.*;
import apap.ti._5.tour_package_2306275701_be.repository.*;
import apap.ti._5.tour_package_2306275701_be.restdto.request.*;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtAuthenticationHelper;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final JwtAuthenticationHelper jwtAuthenticationHelper;

    private UUID parseUuid(String idStr) {
        try {
            return UUID.fromString(idStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid UUID format: " + idStr);
        }
    }

    private void validateCustomerAccess(String targetCustomerId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentRole = jwtAuthenticationHelper.getRole(auth);
        
        // Superadmin boleh akses punya siapa saja (jika diperlukan)
        if ("Superadmin".equalsIgnoreCase(currentRole)) return;

        // Customer hanya boleh akses punya sendiri
        String currentUserId = jwtAuthenticationHelper.getUserId(auth);
        if (!currentUserId.equals(targetCustomerId)) {
            throw new SecurityException("Anda tidak memiliki akses ke data loyalty customer lain.");
        }
    }

    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return jwtAuthenticationHelper.getUserId(auth);
    }

    @Override
    public List<Coupon> getAllCoupons() {
        return couponRepository.findAll();
    }

    @Override
    public List<PurchasedCoupon> getMyCoupons(String customerId) {
        validateCustomerAccess(customerId);
        UUID custUuid = parseUuid(customerId);
        return purchasedCouponRepository.findByCustomerId(custUuid);
    }

    @Override
    public LoyaltyPoints getCustomerPoints(String customerId) {
        validateCustomerAccess(customerId);
        UUID custUuid = parseUuid(customerId);

        return pointsRepository.findByCustomerId(custUuid)
                .orElseGet(() -> {
                    // Jika belum ada record, buat baru dengan 0 poin
                    LoyaltyPoints newPoints = LoyaltyPoints.builder()
                            .customerId(custUuid)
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
        validateCustomerAccess(request.getCustomerId());

        UUID custUuid = parseUuid(request.getCustomerId());

        Coupon coupon = couponRepository.findById(request.getCouponId())
                .orElseThrow(() -> new RuntimeException("Coupon not found"));
        
        // LoyaltyPoints customerPoints = getCustomerPoints(request.getCustomerId());
        LoyaltyPoints customerPoints = pointsRepository.findByCustomerId(custUuid)
                .orElseGet(() -> {
                    LoyaltyPoints newPoints = LoyaltyPoints.builder()
                            .customerId(custUuid)
                            .points(0)
                            .build();
                    return pointsRepository.save(newPoints);
                });

        // 2. Validasi Poin Cukup
        if (customerPoints.getPoints() < coupon.getPoints()) {
            throw new IllegalStateException("Poin tidak mencukupi untuk membeli kupon ini.");
        }

        // 3. Kurangi Poin
        customerPoints.setPoints(customerPoints.getPoints() - coupon.getPoints());
        pointsRepository.save(customerPoints);

        // 4. Generate Code: [5char_coupon]-[5char_customer]-[count]
        String couponNamePart = coupon.getName().replaceAll("\\s+", "");
        if (couponNamePart.length() > 5) couponNamePart = couponNamePart.substring(0, 5);
        couponNamePart = couponNamePart.toUpperCase();

        // --- BAGIAN INI DIUBAH ---
        // Gunakan getCustomerName() bukan getCustomerId()
        String nameRaw = request.getCustomerName();
        
        // Validasi jaga-jaga kalau nama kosong
        if (nameRaw == null || nameRaw.isEmpty()) {
            nameRaw = "USER"; 
        }
        
        // Bersihkan spasi jika ada nama "Alya Putri" jadi "ALYAP"
        String customerNamePart = nameRaw.replaceAll("\\s+", ""); 
        
        if (customerNamePart.length() > 5) customerNamePart = customerNamePart.substring(0, 5);
        customerNamePart = customerNamePart.toUpperCase();
        // --------------------------

        long count = purchasedCouponRepository.count() + 1;
        String uniqueCode = String.format("%s-%s-%d", couponNamePart, customerNamePart, count);

        // 5. Simpan Purchased Coupon
        PurchasedCoupon purchased = PurchasedCoupon.builder()
                .code(uniqueCode)
                .customerId(custUuid)
                .coupon(coupon)
                .purchasedDate(LocalDateTime.now())
                .build();

        return purchasedCouponRepository.save(purchased);
    }

    @Override
    public void addPoints(String customerId, Integer points) {
        // LoyaltyPoints lp = getCustomerPoints(customerId);
        // lp.setPoints(lp.getPoints() + points);
        // pointsRepository.save(lp);
        UUID custUuid = parseUuid(customerId);
        LoyaltyPoints lp = pointsRepository.findByCustomerId(custUuid)
            .orElseGet(() -> LoyaltyPoints.builder()
                .customerId(custUuid)
                .points(0)
                .build());
        
        lp.setPoints(lp.getPoints() + points);
        pointsRepository.save(lp);
    }

    @Override
    public Integer useCoupon(String customerId, String code) {
        UUID custUuid = parseUuid(customerId);
        PurchasedCoupon pc = purchasedCouponRepository.findByCodeAndCustomerId(code, custUuid)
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