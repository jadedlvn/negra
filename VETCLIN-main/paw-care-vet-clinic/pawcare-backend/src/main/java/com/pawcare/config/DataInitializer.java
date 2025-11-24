package com.pawcare.config;

import com.pawcare.entity.*;
import com.pawcare.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired private PetRepository petRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private PrescriptionRepository prescriptionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private OwnerRepository ownerRepository;
    @Autowired private InventoryItemRepository inventoryItemRepository;
    @Autowired private DoctorRepository doctorRepository;

    @Override
    public void run(String... args) {
        if (ownerRepository.count() == 0) {
            seedOwners();
        }
        if (doctorRepository.count() == 0) {
            seedDoctors();
        }
        if (petRepository.count() == 0) {
            seedPetsAndAppointments();
        }
        if (inventoryItemRepository.count() == 0) {
            seedInventory();
        }
        if (userRepository.count() == 0) {
            seedUsers();
        }
    }

    private void seedOwners() {
        Owner maria = new Owner();
        maria.setFullName("Maria Santos");
        maria.setPhone("0917-111-2222");
        maria.setEmail("maria.santos@example.com");
        maria.setAddress("123 Mabini St., Parañaque");
        ownerRepository.save(maria);

        Owner john = new Owner();
        john.setFullName("John Dela Cruz");
        john.setPhone("0917-555-8888");
        john.setEmail("john.dc@example.com");
        john.setAddress("45 Narra St., Makati");
        ownerRepository.save(john);
    }

    private void seedDoctors() {
        Doctor doc = new Doctor();
        doc.setFullName("Dr. Andrea Cruz");
        doc.setPhone("0917-333-4444");
        doc.setEmail("andrea.cruz@pawcare.com");
        doc.setSpecialty("Small Animal Medicine");
        doc.setLicenseNo("PRC-998877");
        doc.setHourlyRate(new BigDecimal("1200.00"));
        doctorRepository.save(doc);
    }

    private void seedPetsAndAppointments() {
        Owner maria = ownerRepository.search("Maria").stream().findFirst().orElse(null);
        Owner john = ownerRepository.search("John").stream().findFirst().orElse(null);

        Pet pet1 = new Pet("Choco", "Canine", "Beagle", "Female", 3, "1234-5678", null, "123 Mabini St.", "N/A");
        if (maria != null) {
            pet1.setOwnerId(maria.getId());
            pet1.setOwner(maria.getFullName());
        }
        petRepository.save(pet1);

        Pet pet2 = new Pet("Mimi", "Feline", "Persian", "Male", 2, "2233-4455", null, "45 Narra St.", "FCCI");
        if (john != null) {
            pet2.setOwnerId(john.getId());
            pet2.setOwner(john.getFullName());
        }
        petRepository.save(pet2);

        appointmentRepository.save(new Appointment(pet1.getId(), pet1.getOwner(),
                LocalDate.now().plusDays(2), "10:00", "Dr. Andrea Cruz", "Pending"));

        Prescription prescription1 = new Prescription(pet1.getId(), pet1.getName(), pet1.getOwner(),
                "Amoxicillin", "250 mg", "Twice daily", "Dr. Andrea Cruz", LocalDate.now());
        prescription1.setPrice(new BigDecimal("950.00"));
        prescriptionRepository.save(prescription1);
    }

    private void seedInventory() {
        InventoryItem item = new InventoryItem();
        item.setName("Amoxicillin 250mg");
        item.setSku("MED-AMOX-250");
        item.setCategory("Medication");
        item.setUnit("Bottle");
        item.setQuantity(25);
        item.setReorderLevel(5);
        item.setUnitPrice(new BigDecimal("120.00"));
        inventoryItemRepository.save(item);
    }

    private void seedUsers() {
        userRepository.save(new User("Admin", "admin"));
        userRepository.save(new User("Dr. Andrea Cruz", "vet"));
        userRepository.save(new User("Daisy", "receptionist"));
        userRepository.save(new User("Paul", "pharmacist"));
    }
}
