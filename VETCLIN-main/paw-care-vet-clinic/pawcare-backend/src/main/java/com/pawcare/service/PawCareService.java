package com.pawcare.service;

import com.pawcare.entity.*;
import com.pawcare.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PawCareService {

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private OwnerRepository ownerRepository;

    @Autowired
    private ProcedureRepository procedureRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PrescriptionRepository prescriptionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OperationLogRepository operationLogRepository;

    @Autowired
    private BillingService billingService;

    // Pet operations
    public List<Pet> getAllPets() {
        return petRepository.findAll();
    }

    public Optional<Pet> getPetById(Long id) {
        return petRepository.findById(id);
    }

    public Pet savePet(Pet pet) {
        syncOwnerName(pet);
        Pet savedPet = petRepository.save(pet);
        logOperation("PET_CREATED", "Added pet " + savedPet.getName(), savedPet.getId());
        return savedPet;
    }

    public Pet updatePet(Long id, Pet pet) {
        pet.setId(id);
        syncOwnerName(pet);
        Pet updatedPet = petRepository.save(pet);
        logOperation("PET_UPDATED", "Updated pet " + updatedPet.getName(), updatedPet.getId());
        return updatedPet;
    }

    public void deletePet(Long id) {
        Optional<Pet> pet = petRepository.findById(id);
        if (pet.isPresent()) {
            logOperation("PET_DELETED", "Deleted pet " + pet.get().getName(), id);
            petRepository.deleteById(id);
        }
    }

    private void syncOwnerName(Pet pet) {
        if (pet.getOwnerId() != null) {
            ownerRepository.findById(pet.getOwnerId())
                    .ifPresent(owner -> pet.setOwner(owner.getFullName()));
        }
    }

    public Pet addProcedureToPet(Long petId, Procedure procedure) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new RuntimeException("Pet not found with id: " + petId));
        if (pet.getProcedures() == null) {
            pet.setProcedures(new java.util.ArrayList<>());
        }

        if (procedure.getPerformedAt() == null) {
            procedure.setPerformedAt(LocalDate.now());
        }
        procedure.setPet(pet);
        Procedure savedProcedure = procedureRepository.save(procedure);
        pet.getProcedures().add(savedProcedure);
        Pet saved = petRepository.save(pet);

        if (savedProcedure.getCost() != null && savedProcedure.getCost().signum() > 0) {
            billingService.billProcedure(saved, savedProcedure);
        }

        return saved;
    }

    public Procedure updateProcedure(Long petId, Long procedureId, Procedure updated) {
        Procedure existing = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new RuntimeException("Procedure not found with id: " + procedureId));
        if (existing.getPet() == null || !existing.getPet().getId().equals(petId)) {
            throw new RuntimeException("Procedure does not belong to the specified pet");
        }
        existing.setPerformedAt(updated.getPerformedAt());
        existing.setName(updated.getName());
        existing.setNotes(updated.getNotes());
        existing.setMedications(updated.getMedications());
        existing.setCategory(updated.getCategory());
        existing.setLabType(updated.getLabType());
        existing.setCost(updated.getCost());
        existing.setVet(updated.getVet());
        return procedureRepository.save(existing);
    }

    public void deleteProcedure(Long petId, Long procedureId) {
        Procedure existing = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new RuntimeException("Procedure not found with id: " + procedureId));
        if (existing.getPet() == null || !existing.getPet().getId().equals(petId)) {
            throw new RuntimeException("Procedure does not belong to the specified pet");
        }
        procedureRepository.delete(existing);
    }

    // Appointment operations
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    public Optional<Appointment> getAppointmentById(Long id) {
        return appointmentRepository.findById(id);
    }

    public Appointment saveAppointment(Appointment appointment) {
        appointment.setStatus("Pending");
        appointment.setCode(appointment.getCode() != null ? appointment.getCode() : generateAppointmentCode(appointment));

        if (appointment.getOwner() == null && appointment.getPetId() != null) {
            petRepository.findById(appointment.getPetId())
                    .ifPresent(p -> appointment.setOwner(p.getOwner()));
        }

        Appointment savedAppointment = appointmentRepository.save(appointment);
        logOperation("APPT_CREATED", "Appointment created for " + savedAppointment.getOwner(), savedAppointment.getPetId());
        return savedAppointment;
    }

    private String generateAppointmentCode(Appointment appointment) {
        LocalDate date = appointment.getDate() != null ? appointment.getDate() : LocalDate.now();
        String time = appointment.getTime() != null ? appointment.getTime().replace(":", "") : "0000";
        long rand = Math.round(Math.random() * 900 + 100);
        return "APT-" + date.toString().replace("-", "") + "-" + time + "-" + rand;
    }

    public Appointment updateAppointment(Long id, Appointment appointment) {
        appointment.setId(id);
        if (appointment.getCode() == null) {
            appointment.setCode(generateAppointmentCode(appointment));
        }
        return appointmentRepository.save(appointment);
    }

    public void deleteAppointment(Long id) {
        logOperation("APPT_DELETED", "Removed appointment #" + id, null);
        appointmentRepository.deleteById(id);
    }

    public Appointment approveAppointment(Long id) {
        Optional<Appointment> appointmentOpt = appointmentRepository.findById(id);
        if (appointmentOpt.isPresent()) {
            Appointment appointment = appointmentOpt.get();
            appointment.setStatus("Approved by Vet");
            logOperation("APPT_APPROVED", "Appointment approved for " + appointment.getOwner(), appointment.getPetId());
            return appointmentRepository.save(appointment);
        }
        throw new RuntimeException("Appointment not found with id: " + id);
    }

    public Appointment markAppointmentDone(Long id) {
        Optional<Appointment> appointmentOpt = appointmentRepository.findById(id);
        if (appointmentOpt.isPresent()) {
            Appointment appointment = appointmentOpt.get();
            appointment.setStatus("Done");
            appointment.setCompletedAt(LocalDate.now());
            logOperation("APPT_DONE", "Appointment done for " + appointment.getOwner(), appointment.getPetId());
            return appointmentRepository.save(appointment);
        }
        throw new RuntimeException("Appointment not found with id: " + id);
    }

    // Prescription operations
    public List<Prescription> getAllPrescriptions() {
        return prescriptionRepository.findAll();
    }

    public Optional<Prescription> getPrescriptionById(Long id) {
        return prescriptionRepository.findById(id);
    }

    public Prescription savePrescription(Prescription prescription) {
        if (prescription.getPetId() != null) {
            petRepository.findById(prescription.getPetId()).ifPresent(p -> {
                prescription.setPet(p.getName());
                if (prescription.getOwner() == null) {
                    prescription.setOwner(p.getOwner());
                }
            });
        }
        Prescription savedPrescription = prescriptionRepository.save(prescription);
        logOperation("RX_CREATED", "Rx issued for " + savedPrescription.getPet() + " (" + savedPrescription.getDrug() + ")", savedPrescription.getPetId());
        return savedPrescription;
    }

    public Prescription updatePrescription(Long id, Prescription prescription) {
        prescription.setId(id);
        return prescriptionRepository.save(prescription);
    }

    public void deletePrescription(Long id) {
        prescriptionRepository.deleteById(id);
    }

    public Prescription archivePrescription(Long id, boolean archived) {
        Prescription rx = prescriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Prescription not found with id: " + id));
        rx.setArchived(archived);
        return prescriptionRepository.save(rx);
    }

    public Prescription dispensePrescription(Long id) {
        Optional<Prescription> prescriptionOpt = prescriptionRepository.findById(id);
        if (prescriptionOpt.isPresent()) {
            Prescription prescription = prescriptionOpt.get();
            prescription.setDispensed(true);
            prescription.setDispensedAt(LocalDate.now());
            logOperation("RX_DISPENSED", "Rx dispensed for " + prescription.getPet(), prescription.getPetId());
            return prescriptionRepository.save(prescription);
        }
        throw new RuntimeException("Prescription not found with id: " + id);
    }

    // User operations
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public User saveUser(User user) {
        return userRepository.save(user);
    }

    public User updateUser(Long id, User user) {
        user.setId(id);
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    // Operation log operations
    public List<OperationLog> getOperationLogsBetween(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(23, 59, 59);
        return operationLogRepository.findByDateRange(start, end);
    }

    private void logOperation(String type, String message, Long petId) {
        OperationLog log = new OperationLog();
        log.setTs(LocalDateTime.now());
        log.setType(type);
        log.setMessage(message);
        log.setPetId(petId);
        operationLogRepository.save(log);
    }
}

