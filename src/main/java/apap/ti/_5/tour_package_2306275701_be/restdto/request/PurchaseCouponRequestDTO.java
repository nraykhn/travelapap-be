package apap.ti._5.tour_package_2306275701_be.restdto.request;

import java.util.UUID;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseCouponRequestDTO {
    private String customerId;
    private UUID couponId;
    private String customerName;
}
