package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PackageServiceImpl implements PackageService {

    private final PackageRepository packageRepository;
    private final PlanRepository planRepository;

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

    @Override
    public PackageDetailResponseDTO getDetailById(String id) {
        var pkg = packageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Package not found"));

        var plans = planRepository.findByPackageEntityId(id).stream()
                .map(plan -> PlanResponseDTO.builder()
                        .id(plan.getId().toString())
                        .name(plan.getName())
                        .activityType(plan.getActivityType())
                        .price(plan.getPrice())
                        .startDate(plan.getStartDate().toString())
                        .endDate(plan.getEndDate().toString())
                        .startLocation(plan.getStartLocation())
                        .endLocation(plan.getEndLocation())
                        .status(plan.getStatus())
                        .build())
                .collect(Collectors.toList());

        return PackageDetailResponseDTO.builder()
                .id(pkg.getId())
                .packageName(pkg.getPackageName())
                .userId(pkg.getUserId())
                .quota(pkg.getQuota())
                .price(pkg.getPrice())
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate().toString())
                .endDate(pkg.getEndDate().toString())
                .plans(plans)
                .build();
    }
}
