package com.driverent.admin;

import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.model.Booking;
import com.driverent.admin.model.PaymentRecord;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.DriveRentService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class DriveRentServiceDemoTest {

    @Test
    void demoWorkflowSupportsCrudBookingTransitionsAndRefundGuards() {
        DriveRentService service = new DriveRentService(new FirebaseConfig());
        service.enterDemoPreview();
        assertTrue(service.isDemoMode());

        List<Vehicle> initial = service.listVehicles().join();
        assertFalse(initial.isEmpty());

        // Cannot delete vehicle with active booking
        assertThrows(CompletionException.class, () -> service.deleteVehicle("veh-mahindra-xuv700-2025").join());

        // Add & delete new vehicle
        Vehicle v = new Vehicle();
        v.setId("veh-test-01");
        v.setMake("Tata");
        v.setModel("Harrier XZ+");
        v.setYear(2025);
        v.setCategoryId("suv");
        v.setCategoryName("SUV & MUV");
        v.setDailyRate(4200);
        v.setSecurityDeposit(8000);
        v.setLicensePlate("KA-21-TEST-1");
        v.setLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        service.saveVehicle(v, true).join();
        assertTrue(service.listVehicles().join().stream().anyMatch(x -> "veh-test-01".equals(x.getId())));

        service.deleteVehicle("veh-test-01").join();
        assertFalse(service.listVehicles().join().stream().anyMatch(x -> "veh-test-01".equals(x.getId())));

        // Approve pending booking
        Booking pending = service.listBookings().join().stream()
                .filter(b -> "pending".equals(b.getStatus())).findFirst().orElseThrow();
        service.updateBookingStatus(pending.getId(), "confirmed", "").join();
        assertEquals("confirmed", service.listBookings().join().stream()
                .filter(b -> b.getId().equals(pending.getId())).findFirst().orElseThrow().getStatus());

        // Payment refund over-limit throws
        PaymentRecord pay = service.listPayments().join().get(0);
        assertThrows(CompletionException.class,
                () -> service.processPaymentAction(pay.getId(), "refund", 999999.0, "Too much", "").join());
    }
}
