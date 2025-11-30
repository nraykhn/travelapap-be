package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.model.*;
import apap.ti._5.tour_package_2306275701_be.restdto.request.*;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.LoyaltyService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/loyalty")
@RequiredArgsConstructor
public class LoyaltyRestController {

    private final LoyaltyService loyaltyService;
    // private static final String API_KEY = "SECRET-BILL-KEY"; 
    @Value("${tour-package-be.app.apiKey}") 
    private String internalApiKey;// Mock API Key

    // --- CUSTOMER FEATURES ---

    @GetMapping("/coupons")
    public ResponseEntity<?> getAllCoupons() {
        var data = loyaltyService.getAllCoupons();
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), data));
    }

    @GetMapping("/my-coupons")
    public ResponseEntity<?> getMyCoupons(@RequestParam String customerId) {
        // Karena non-RBAC, customerId dikirim via query param
        var data = loyaltyService.getMyCoupons(customerId);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), data));
    }

    @GetMapping("/points")
    public ResponseEntity<?> getPoints(@RequestParam String customerId) {
        var data = loyaltyService.getCustomerPoints(customerId);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), data));
    }

    @PostMapping("/purchase")
    public ResponseEntity<?> purchaseCoupon(@RequestBody PurchaseCouponRequestDTO request) {
        try {
            var data = loyaltyService.purchaseCoupon(request);
            return ResponseEntity.ok(new BaseResponseDTO<>(200, "Coupon Purchased", new Date(), data));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new BaseResponseDTO<>(400, e.getMessage(), new Date(), null));
        }
    }

    // --- ADMIN FEATURES ---

    @PostMapping("/coupons/create")
    public ResponseEntity<?> createCoupon(@RequestBody CreateCouponRequestDTO request) {
        var data = loyaltyService.createCoupon(request);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Coupon Created", new Date(), data));
    }

    @PutMapping("/coupons/{id}/edit")
    public ResponseEntity<?> updateCoupon(@PathVariable UUID id, @RequestBody CreateCouponRequestDTO request) {
        var data = loyaltyService.updateCoupon(id, request);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Coupon Updated", new Date(), data));
    }

    // --- SERVICE TO SERVICE (BILLING) ---

    @PostMapping("/points/add")
    public ResponseEntity<?> debugAddPoints(@RequestBody AddPointsRequestDTO request) {
        loyaltyService.addPoints(request.getCustomerId(), request.getPoints());
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Points Added (Debug)", new Date(), null));
    }

    // @PostMapping("/internal/add-points")
    // public ResponseEntity<?> addPoints(@RequestHeader("X-API-KEY") String key, @RequestBody AddPointsRequestDTO request) {
    //     if (!API_KEY.equals(key)) return ResponseEntity.status(403).body("Invalid API Key");
        
    //     loyaltyService.addPoints(request.getCustomerId(), request.getPoints());
    //     return ResponseEntity.ok(new BaseResponseDTO<>(200, "Points Added", new Date(), null));
    // }
    @PostMapping("/internal/add-points")
    public ResponseEntity<?> addPointsInternal(
            @RequestHeader("X-API-KEY") String apiKey, 
            @RequestBody AddPointsRequestDTO request
    ) {
        if (!internalApiKey.equals(apiKey)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid API Key");
        }
        
        loyaltyService.addPoints(request.getCustomerId(), request.getPoints());
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Points Added", new Date(), null));
    }

    // @PostMapping("/internal/use-coupon")
    // public ResponseEntity<?> useCoupon(@RequestHeader("X-API-KEY") String key, @RequestBody UseCouponRequestDTO request) {
    //     if (!API_KEY.equals(key)) return ResponseEntity.status(403).body("Invalid API Key");

    //     Integer discount = loyaltyService.useCoupon(request.getCustomerId(), request.getCode());
    //     return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), discount));
    // }

    @PostMapping("/internal/use-coupon")
    public ResponseEntity<Integer> useCouponInternal(
            @RequestHeader("X-API-KEY") String apiKey, 
            @RequestBody UseCouponRequestDTO request
    ) {
        if (!internalApiKey.equals(apiKey)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(0);
        }

        Integer discount = loyaltyService.useCoupon(request.getCustomerId(), request.getCode());
        // Mengembalikan direct integer sesuai request spec
        return ResponseEntity.ok(discount);
    }
}