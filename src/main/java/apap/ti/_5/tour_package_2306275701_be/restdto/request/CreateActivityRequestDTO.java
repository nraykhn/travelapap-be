package apap.ti._5.tour_package_2306275701_be.restdto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateActivityRequestDTO {
    @NotBlank(message = "Activity Name tidak boleh kosong")
    private String activityName;

    @NotBlank(message = "Activity Item tidak boleh kosong")
    private String activityItem;

    @NotNull(message = "Capacity tidak boleh kosong")
    @Min(value = 1, message = "Capacity minimal 1")
    private Integer capacity;

    @NotNull(message = "Price tidak boleh kosong")
    @Min(value = 1, message = "Price harus lebih dari 0")
    private Long price;

    @NotBlank(message = "Activity Type tidak boleh kosong")
    private String activityType; // Flight, Accommodation, Vehicle Rental

    @NotNull(message = "Start Date tidak boleh kosong")
    @FutureOrPresent(message = "Start Date harus masa depan atau hari ini")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate;

    @NotNull(message = "End Date tidak boleh kosong")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate;

    @NotBlank(message = "Start Location tidak boleh kosong")
    private String startLocation;

    @NotBlank(message = "End Location tidak boleh kosong")
    private String endLocation;
}