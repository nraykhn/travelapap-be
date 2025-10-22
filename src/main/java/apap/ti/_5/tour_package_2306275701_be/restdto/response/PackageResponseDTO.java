package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackageResponseDTO {
    private UUID id;
    private String name;
    private String period;
    private Integer quota;
    private Double price;
    private String status;
    private String userId;
}
