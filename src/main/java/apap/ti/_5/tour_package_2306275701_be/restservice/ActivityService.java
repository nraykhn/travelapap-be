package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityService {
    List<ActivityResponseDTO> getAllActivities(Boolean isDeleted, String activityType, 
                                               String search, String startLocation, String endLocation,
                                               LocalDateTime startDate, LocalDateTime endDate); 
    ActivityResponseDTO getActivityById(String id);
    ActivityResponseDTO createActivity(CreateActivityRequestDTO request);
    ActivityResponseDTO updateActivity(String id, UpdateActivityRequestDTO request);
    void deleteActivity(String id);
}