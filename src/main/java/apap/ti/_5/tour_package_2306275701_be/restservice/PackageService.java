package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import java.util.List;

public interface PackageService {
    List<PackageResponseDTO> getAllPackages();
    PackageDetailResponseDTO getDetailById(String id);
    PackageResponseDTO createPackage(CreatePackageRequestDTO request);
}
