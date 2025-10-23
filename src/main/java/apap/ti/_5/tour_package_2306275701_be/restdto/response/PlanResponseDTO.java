package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlanResponseDTO {
    private String id; // dikirim sebagai String UUID agar mudah dibaca di FE
    private String name;
    private String activityType;
    private Long price;
    private String startDate;
    private String endDate;
    private String startLocation;
    private String endLocation;
    private String status;
}
