package apap.ti._5.tour_package_2306275701_be.restdto.request;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCouponRequestDTO {
    private String name;
    private String description;
    private Integer points;
    private Integer percentOff;
}
