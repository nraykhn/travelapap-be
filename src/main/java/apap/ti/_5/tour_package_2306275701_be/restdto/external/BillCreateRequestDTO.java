package apap.ti._5.tour_package_2306275701_be.restdto.external;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder             
@AllArgsConstructor 
@NoArgsConstructor
public class BillCreateRequestDTO {
    private String customerId;
    private String serviceName;       
    private String serviceReferenceId; 
    private String description;
    private Long amount;
    
}
