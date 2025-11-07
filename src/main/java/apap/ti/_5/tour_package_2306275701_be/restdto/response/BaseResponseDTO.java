package apap.ti._5.tour_package_2306275701_be.restdto.response;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Data;

/**
 * Data Transfer Object (DTO) generik yang berfungsi sebagai wrapper
 * respons standar untuk semua endpoint REST API.
 * Ini memastikan format respons yang konsisten.
 * @param <T> Tipe data generik untuk payload (data) yang akan dikirim.
 */
@AllArgsConstructor
@NoArgsConstructor
@Data // Mencakup @Getter, @Setter, @ToString, dll.
@Builder
public class BaseResponseDTO<T> {
    private int status; // Kode status HTTP (misal: 200, 404, 500)
    private String message; // Pesan deskriptif (misal: "Success", "Error Message")

    // Mengatur format timestamp JSON ke String dengan zona waktu Asia/Jakarta
    @JsonFormat(shape = JsonFormat.Shape.STRING, timezone = "Asia/Jakarta")
    private Date timestamp; // Waktu saat respons dibuat

    private T data; // Payload data generik (bisa berupa objek, list, atau null)
}