package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackageDetailResponseDTO {
    private String id;
    private String packageName;
    private String userId;
    private Integer quota;
    private Long price;
    private String status;
    private String startDate;
    private String endDate;
    private List<PlanResponseDTO> plans;
}
