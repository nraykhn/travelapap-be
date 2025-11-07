package apap.ti._5.tour_package_2306275701_be.restdto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data Transfer Object (DTO) untuk request (Update)
 * sebuah {OrderedQuantity}.
 * DTO ini hanya berisi field yang dapat diubah (kuota pesanan).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOrderedQuantityRequestDTO {
    
    @NotNull(message = "Ordered Quota tidak boleh kosong")
    @Min(value = 1, message = "Ordered Quota minimal 1") // Kuantitas baru minimal 1
    private Integer orderedQuota; // Jumlah kuota baru yang dipesan
}