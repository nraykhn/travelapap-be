package apap.ti._5.tour_package_2306275701_be.util;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import com.github.javafaker.Faker;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Arrays;
import java.util.Random;
import java.util.UUID;

@Component
public class DataSeeder {
    @Autowired
    private ActivityRepository activityRepository;

    // Formatter untuk ID
    private final DateTimeFormatter idDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");

    // Daftar Provinsi
    private static final List<String> PROVINCE_LIST = Arrays.asList(
            "Aceh", "Bali", "Banten", "Bengkulu", "Daerah Istimewa Yogyakarta",
            "DKI Jakarta", "Gorontalo", "Jambi", "Jawa Barat", "Jawa Tengah",
            "Jawa Timur", "Kalimantan Barat", "Kalimantan Selatan", "Kalimantan Tengah",
            "Kalimantan Timur", "Kalimantan Utara", "Kepulauan Bangka Belitung",
            "Kepulauan Riau", "Lampung", "Maluku", "Maluku Utara", "Nusa Tenggara Barat",
            "Nusa Tenggara Timur", "Papua", "Papua Barat", "Papua Barat Daya",
            "Papua Pegunungan", "Papua Selatan", "Papua Tengah", "Riau",
            "Sulawesi Barat", "Sulawesi Selatan", "Sulawesi Tengah", "Sulawesi Tenggara",
            "Sulawesi Utara", "Sumatera Barat", "Sumatera Selatan", "Sumatera Utara"
    );

    // Daftar Airline
    private record Airline(String name, String code) {}
    private static final List<Airline> AIRLINE_LIST = Arrays.asList(
        new Airline("Garuda Indonesia", "GA"), new Airline("Lion Air", "JT"),
        new Airline("Batik Air", "ID"), new Airline("Citilink", "QG"),
        new Airline("Sriwijaya Air", "SJ"), new Airline("Super Air Jet", "IU"),
        new Airline("AirAsia Indonesia", "QZ"), new Airline("TransNusa", "8B"),
        new Airline("NAM Air", "IN"), new Airline("Pelita Air", "IP")
    );

    // Daftar Mobil
    private static final List<String> CAR_MODEL_LIST = Arrays.asList(
            "Toyota Avanza", "Daihatsu Xenia", "Honda Brio", "Toyota Rush", "Daihatsu Terios",
            "Mitsubishi Pajero Sport", "Toyota Fortuner", "Toyota Kijang Innova", "Mitsubishi Xpander",
            "Daihatsu Sigra", "Toyota Calya", "Hyundai Stargazer", "Hyundai Creta",
            "Honda HR-V", "Toyota Raize"
    );

    // Daftar Tipe Kamar
    private static final List<String> ROOM_TYPE_LIST = Arrays.asList(
            "Standard Room", "Superior Room", "Deluxe Room", "Junior Suite", "Executive Suite",
            "Presidential Suite", "Family Room", "Connecting Rooms", "Studio Room", "Cabana Room"
    );

    private final Random random = new Random();

    // Helper untuk provinsi acak
    private String getRandomProvince() {
        return PROVINCE_LIST.get(random.nextInt(PROVINCE_LIST.size()));
    }

    // Helper untuk airline acak
    private Airline getRandomAirline() {
        return AIRLINE_LIST.get(random.nextInt(AIRLINE_LIST.size()));
    }

    // Helper untuk mobil acak
    private String getRandomCarModel() {
        return CAR_MODEL_LIST.get(random.nextInt(CAR_MODEL_LIST.size()));
    }

    // Helper untuk kamar acak
    private String getRandomRoomType() {
        return ROOM_TYPE_LIST.get(random.nextInt(ROOM_TYPE_LIST.size()));
    }

    // Helper untuk ID
    private synchronized String generateActivityId(LocalDateTime date) {
        String prefix = "ACT-" + date.format(idDateFormatter) + "-";
        Activity lastActivity = activityRepository.findTopByIdStartingWithOrderByIdDesc(prefix);
        int nextNum = 1;
        if (lastActivity != null) {
            try {
                String lastId = lastActivity.getId();
                String lastNumStr = lastId.substring(lastId.lastIndexOf('-') + 1);
                nextNum = Integer.parseInt(lastNumStr) + 1;
            } catch (Exception e) {
                nextNum = 1;
            }
        }
        return prefix + String.format("%03d", nextNum);
    }

    @PostConstruct
    public void seedActivities() {
        if (activityRepository.count() > 0) {
            return;
        }

        Faker faker = new Faker();
        String dummyVendorId = UUID.randomUUID().toString();
        // DATA YANG DIJAMIN COCOK UNTUK TESTING
        String flightStartLoc = "DKI Jakarta";
        String flightEndLoc = "Bali";
        String flightAirlineName = "Garuda Indonesia";
        String flightAirlineCode = "GA";
        Activity guaranteedFlight = Activity.builder()
                .userId(dummyVendorId)
                .activityName(String.format("%s (%s to %s)", flightAirlineName, flightStartLoc, flightEndLoc))
                .activityItem(String.format("%s-737 (Seeder)", flightAirlineCode))
                .capacity(50)
                .price(1500000L)
                .activityType("Flight")
                .startDate(LocalDateTime.of(2025, 12, 25, 8, 0))
                .endDate(LocalDateTime.of(2025, 12, 25, 10, 30))
                .startLocation(flightStartLoc)
                .endLocation(flightEndLoc)
                .build();
        guaranteedFlight.setId(generateActivityId(guaranteedFlight.getStartDate())); 
        activityRepository.save(guaranteedFlight);

        Activity guaranteedHotel = Activity.builder()
                .userId(dummyVendorId)
                .activityName("Hotel Bintang Lima (Seeder)")
                .activityItem("Deluxe Room")
                .capacity(50)
                .price(1200000L)
                .activityType("Accommodation")
                .startDate(LocalDateTime.of(2025, 12, 25, 8, 0))
                .endDate(LocalDateTime.of(2025, 12, 25, 10, 30))
                .startLocation("Bali")
                .endLocation("Bali")
                .build();
        guaranteedHotel.setId(generateActivityId(guaranteedHotel.getStartDate())); 
        activityRepository.save(guaranteedHotel);

        Activity guaranteedCar = Activity.builder()
                .userId(dummyVendorId)
                .activityName("Rental Mobil Bali (Seeder)")
                .activityItem("Toyota Avanza")
                .capacity(50)
                .price(400000L)
                .activityType("Vehicle Rental")
                .startDate(LocalDateTime.of(2025, 12, 25, 8, 0))
                .endDate(LocalDateTime.of(2025, 12, 25, 10, 30))
                .startLocation("Bali")
                .endLocation("Bali")
                .build();
        guaranteedCar.setId(generateActivityId(guaranteedCar.getStartDate())); 
        activityRepository.save(guaranteedCar);

        // 2. DATA ACAK
        List<String> types = List.of("Flight", "Accommodation", "Vehicle Rental");

        for (String type : types) {
            for (int i = 0; i < 20; i++) {
                
                String startLoc = getRandomProvince(); 
                String endLoc;
                String activityName;
                String activityItem;
                long price;
                LocalDateTime startDate = LocalDateTime.of(faker.number().numberBetween(2022, 2025), faker.number().numberBetween(1, 12), faker.number().numberBetween(1, 28), faker.number().numberBetween(0, 23), faker.number().numberBetween(0, 59));
                LocalDateTime endDate;

                if ("Accommodation".equals(type)) {
                    endLoc = startLoc; 
                    activityName = faker.company().name() + " Hotel";
                    activityItem = getRandomRoomType();
                    price = faker.number().numberBetween(500000L, 2000000L);
                    endDate = startDate.plusDays(faker.number().numberBetween(1, 7));
                
                } else if ("Flight".equals(type)) {
                    do {
                        endLoc = getRandomProvince();
                    } while (endLoc.equals(startLoc));
                    Airline randomAirline = getRandomAirline();
                    activityName = String.format("%s (%s to %s)", 
                                                 randomAirline.name(), 
                                                 startLoc, 
                                                 endLoc);
                    activityItem = String.format("%s-%d", 
                                                 randomAirline.code(), 
                                                 faker.number().numberBetween(100, 999));
                    price = faker.number().numberBetween(700000L, 5000000L);
                    endDate = startDate.plusHours(faker.number().numberBetween(1, 8));

                } else {
                    endLoc = startLoc; 
                    activityName = faker.company().name() + " Car Rental";
                    activityItem = getRandomCarModel();
                    price = faker.number().numberBetween(250000L, 1000000L);
                    endDate = startDate.plusDays(faker.number().numberBetween(1, 10));
                }

                Activity randomActivity = Activity.builder()
                        .userId(UUID.randomUUID().toString())
                        .activityName(activityName)
                        .activityItem(activityItem)
                        .capacity(faker.number().numberBetween(10, 100))
                        .price(price)
                        .activityType(type)
                        .startDate(startDate)
                        .endDate(endDate)
                        .startLocation(startLoc)
                        .endLocation(endLoc)
                        .build();
                randomActivity.setId(generateActivityId(startDate)); // Set ID
                activityRepository.save(randomActivity);
            }
        }
    }
}