package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "loyalty_points")
public class LoyaltyPoints {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id; // Ini saya gatau harusnya ada atau ga

    @Column(nullable = false, unique = true)
    private UUID customerId; // Harusnya UUID

    @Column(nullable = false)
    private Integer points; // Int  
}