package com.driverent.admin;

import com.driverent.admin.model.Booking;
import com.driverent.admin.model.CustomerProfile;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.DriveRentService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SupabaseRestMapperTest {

    @Test
    void mapsPostgrestSnakeCaseRowsToDomainModels() {
        Vehicle v = DriveRentService.mapVehicle(Map.of(
                "id", "veh-1",
                "make", "Tata",
                "model", "Nexon.ev",
                "year", 2025.0,
                "title", "2025 Tata Nexon.ev",
                "category_id", "electric",
                "category_name", "Electric",
                "daily_rate", 3200.0,
                "security_deposit", 6000.0,
                "features", List.of("360 Camera", "Fast Charge")
        ));
        assertEquals("veh-1", v.getId());
        assertEquals(3200.0, v.getDailyRate(), 0.01);
        assertEquals(6000.0, v.getSecurityDeposit(), 0.01);
        assertEquals(List.of("360 Camera", "Fast Charge"), v.getFeatures());

        CustomerProfile c = DriveRentService.mapCustomer(Map.of(
                "id", "u-1",
                "email", "karthik@example.in",
                "full_name", "Karthik Gowda",
                "city", "Sullia",
                "district", "Dakshina Kannada",
                "state", "Karnataka",
                "pin_code", "574239",
                "license_verified", true
        ));
        assertEquals("Sullia", c.getCity());
        assertEquals("574239", c.getPinCode());
        assertTrue(c.isLicenseVerified());

        Booking b = DriveRentService.mapBooking(Map.of(
                "id", "bk-1",
                "booking_code", "DR-2026-KA1",
                "pickup_date", "2026-07-01T04:30:00Z",
                "return_date", "2026-07-04T04:30:00Z",
                "total_amount", 17928.0
        ));
        assertEquals("DR-2026-KA1", b.getBookingCode());
        assertEquals(17928.0, b.getTotalAmount(), 0.01);
        assertNotNull(b.getPickupDate());
    }
}
