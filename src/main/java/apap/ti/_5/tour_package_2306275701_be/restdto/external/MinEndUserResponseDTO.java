package apap.ti._5.tour_package_2306275701_be.restdto.external;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinEndUserResponseDTO {
    private String id;
    private String username;
    private String roleName;
    private String name;
}