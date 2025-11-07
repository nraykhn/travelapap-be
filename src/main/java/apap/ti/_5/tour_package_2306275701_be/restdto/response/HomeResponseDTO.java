package apap.ti._5.tour_package_2306275701_be.restdto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object (DTO) untuk response data
 * yang dibutuhkan oleh halaman 'Home' (Beranda) aplikasi.
 * Berisi konten seperti judul dan daftar menu.
 */
@Data // Mencakup @Getter, @Setter, @ToString, dll.
@NoArgsConstructor
@AllArgsConstructor
public class HomeResponseDTO {
    private String title; // Judul utama halaman
    private String subtitle; // Subjudul atau deskripsi singkat
    private String[] menus; // Daftar menu (sebagai array string)
}