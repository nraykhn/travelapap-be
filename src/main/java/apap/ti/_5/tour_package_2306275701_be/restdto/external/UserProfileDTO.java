package apap.ti._5.tour_package_2306275701_be.restdto.external;

import lombok.Data;
import java.util.UUID;

@Data
public class UserProfileDTO {
    private UUID id;
    private String username;
    private String name;
    private String email;
    private Boolean gender;
    private String roleName;
    private Boolean isDeleted;
}