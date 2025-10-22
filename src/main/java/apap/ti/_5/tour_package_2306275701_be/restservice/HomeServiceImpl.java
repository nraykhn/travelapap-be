package apap.ti._5.tour_package_2306275701_be.restservice;
import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import org.springframework.stereotype.Service;

@Service
public class HomeServiceImpl implements HomeService {

    @Override
    public HomeResponseDTO getHomeContent() {
        return new HomeResponseDTO(
            "Tour Package Management System",
            "Manage your tour packages, activities, and plans efficiently",
            new String[] { "Activities", "Packages", "Reports" }
        );
    }
}

