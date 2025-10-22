package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class HomeRestController {

    private final HomeService homeService;

    @GetMapping
    public ResponseEntity<BaseResponseDTO<HomeResponseDTO>> getHomePage() {
        HomeResponseDTO data = homeService.getHomeContent();

        BaseResponseDTO<HomeResponseDTO> response = new BaseResponseDTO<>(
                200,
                "Success",
                new Date(),
                data
        );

        return ResponseEntity.ok(response);
    }
}
