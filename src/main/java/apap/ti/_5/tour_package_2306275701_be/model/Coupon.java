package apap.ti._5.tour_package_2306275701_be.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "coupon")
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id; // UUID

    @Column(nullable = false)
    private String name; // String

    @Column(nullable = false)
    private String description; // String

    @Column(nullable = false)
    private Integer points; // Int

    @Column(nullable = false)
    private Integer percentOff; // Int

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdDate; //LocalDateTime

    @UpdateTimestamp
    private LocalDateTime updatedDate; //LocalDateTime
}