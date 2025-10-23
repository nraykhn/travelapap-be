package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PackageServiceImpl implements PackageService {

    private final PackageRepository packageRepository;

    @Override
    public List<PackageResponseDTO> getAllPackages() {
        return packageRepository.findAll().stream()
                .map(pkg -> PackageResponseDTO.builder()
                        .id(pkg.getId())
                        .userId(pkg.getUserId())
                        .packageName(pkg.getPackageName())
                        .quota(pkg.getQuota())
                        .price(pkg.getPrice())
                        .status(pkg.getStatus())
                        .startDate(pkg.getStartDate())
                        .endDate(pkg.getEndDate())
                        .build())
                .toList();
    }
}
