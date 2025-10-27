package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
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
                .startDate(pkg.getStartDate() != null ? pkg.getStartDate().toString() : null)
 	        .endDate(pkg.getEndDate() != null ? pkg.getEndDate().toString() : null)
                .plans(plans)
                .build();
    }

    @Override
    public PackageResponseDTO createPackage(CreatePackageRequestDTO request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }

        // List<Package> existing = packageRepository.findByUserId(request.getUserId());
        // int nextNumber = existing.size() + 1;
        // String formattedNumber = String.format("%03d", nextNumber);
        String lastId = packageRepository.findLastIdByUserId(request.getUserId());
        int nextNumber = 1;
        
        if (lastId != null) {
                String[] parts = lastId.split("-");
                String lastNumberStr = parts[parts.length - 1];
                nextNumber = Integer.parseInt(lastNumberStr) + 1;
        }
        
        String formattedNumber = String.format("%03d", nextNumber);
        String packageId = "PACK-" + request.getUserId() + "-" + formattedNumber;

        Package newPackage = Package.builder()
                .id(packageId)
                .packageName(request.getPackageName())
                .userId(request.getUserId())
                .quota(request.getQuota())
                .price(0L)
                .status("Pending")
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();

        packageRepository.save(newPackage);

        return PackageResponseDTO.builder()
                .id(newPackage.getId())
                .packageName(newPackage.getPackageName())
                .userId(newPackage.getUserId())
                .quota(newPackage.getQuota())
                .price(newPackage.getPrice())
                .status(newPackage.getStatus())
                .startDate(newPackage.getStartDate())
                .endDate(newPackage.getEndDate())
                .build();
    }
}
