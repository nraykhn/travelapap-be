package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.ActivityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/activity")
@RequiredArgsConstructor
public class ActivityRestController {

    private final ActivityService activityService;

    @GetMapping
    public ResponseEntity<BaseResponseDTO<List<ActivityResponseDTO>>> getAllActivities(
            @RequestParam(required = false) Boolean isDeleted,
            @RequestParam(required = false) String activityType,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String startLocation,
            @RequestParam(required = false) String endLocation,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate, 
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate    
    ) {
        var data = activityService.getAllActivities(isDeleted, activityType, search, startLocation, endLocation, startDate, endDate);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseDTO<ActivityResponseDTO>> getActivityById(@PathVariable String id) {
        try {
            var data = activityService.getActivityById(id);
            return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), data));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(404, e.getMessage(), new Date(), null));
        }
    }

    @PostMapping("/create")
    public ResponseEntity<BaseResponseDTO<ActivityResponseDTO>> createActivity(@Valid @RequestBody CreateActivityRequestDTO request) {
        try {
            var data = activityService.createActivity(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(new BaseResponseDTO<>(201, "Activity created", new Date(), data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(400, e.getMessage(), new Date(), null));
        }
    }

    @PutMapping("/{id}/edit")
    public ResponseEntity<BaseResponseDTO<ActivityResponseDTO>> updateActivity(@PathVariable String id, @Valid @RequestBody UpdateActivityRequestDTO request) {
        try {
            var data = activityService.updateActivity(id, request);
            return ResponseEntity.ok(new BaseResponseDTO<>(200, "Activity updated", new Date(), data));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(404, e.getMessage(), new Date(), null));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(400, e.getMessage(), new Date(), null));
        }
    }

    @DeleteMapping("/{id}/delete")
    public ResponseEntity<BaseResponseDTO<String>> deleteActivity(@PathVariable String id) {
        try {
            activityService.deleteActivity(id);
            return ResponseEntity.ok(new BaseResponseDTO<>(200, "Activity deleted", new Date(), "Activity soft-deleted successfully"));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(404, e.getMessage(), new Date(), null));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(400, e.getMessage(), new Date(), null));
        }
    }
}