package apap.ti._5.tour_package_2306275701_be.restdto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Data Transfer Object (DTO) untuk request (Create)
 * sebuah {OrderedQuantity}.
 * Digunakan sebagai Body (Payload) saat menambahkan aktivitas ke plan.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderedQuantityRequestDTO {

    @NotNull(message = "Plan ID tidak boleh kosong")
    private UUID planId; // ID dari Plan yang akan ditambahkan aktivitas

    @NotNull(message = "Activity ID tidak boleh kosong")
    private String activityId; // ID dari Activity yang dipilih

    @NotNull(message = "Ordered Quota tidak boleh kosong")
    @Min(value = 1, message = "Ordered Quota minimal 1") // Validasi kuota minimal 1
    private Integer orderedQuota; // Jumlah kuota yang dipesan
}