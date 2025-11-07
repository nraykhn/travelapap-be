package apap.ti._5.tour_package_2306275701_be.restservice;
import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;

/**
 * Interface Service untuk logika bisnis yang terkait dengan halaman 'Home'.
 */
public interface HomeService {
    
    // Mengambil data yang diperlukan untuk ditampilkan di halaman beranda.
    HomeResponseDTO getHomeContent();
}