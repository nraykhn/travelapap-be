package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "purchased_coupon")
public class PurchasedCoupon {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id; // UUID
 
    @Column(nullable = false, unique = true)
    private String code; // String

    @Column(nullable = false)
    private UUID customerId; // Harusnya UUID dari Customer

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon; // Ini saya ga tau ada atau ga 

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime purchasedDate; // LocalDateTime

    private LocalDateTime usedDate; // LocalDateTime
}