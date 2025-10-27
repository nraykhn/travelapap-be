package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PackageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/package")
@RequiredArgsConstructor
public class PackageRestController {

    private final PackageService packageService;

    @GetMapping
    public ResponseEntity<BaseResponseDTO<List<PackageResponseDTO>>> getAllPackages() {
        var data = packageService.getAllPackages();
        var response = new BaseResponseDTO<>(
                200,
                "Success",
                new Date(),
                data
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PackageDetailResponseDTO> getDetailPackage(@PathVariable String id) {
        return ResponseEntity.ok(packageService.getDetailById(id));
    }

    @PostMapping("/create")
    public ResponseEntity<BaseResponseDTO<PackageResponseDTO>> createPackage(@RequestBody CreatePackageRequestDTO request) {
        var created = packageService.createPackage(request);

        BaseResponseDTO<PackageResponseDTO> response = new BaseResponseDTO<>(
            201,
            "Package created successfully",
            new Date(),
            created
        );

        return ResponseEntity.status(201).body(response);
    }



}
