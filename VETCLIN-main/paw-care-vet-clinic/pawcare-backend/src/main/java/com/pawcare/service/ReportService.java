package com.pawcare.service;

import com.pawcare.dto.ReportSummary;
import com.pawcare.entity.Appointment;
import com.pawcare.entity.Pet;
import com.pawcare.entity.Procedure;
import com.pawcare.repository.AppointmentRepository;
import com.pawcare.repository.PetRepository;
import com.pawcare.repository.PrescriptionRepository;
import com.pawcare.repository.SaleRepository;
import com.pawcare.util.MoneyUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final PetRepository petRepository;
    private final AppointmentRepository appointmentRepository;
    private final SaleRepository saleRepository;
    private final PawCareService pawCareService;
    private final PrescriptionRepository prescriptionRepository;

    public ReportService(PetRepository petRepository,
                         AppointmentRepository appointmentRepository,
                         SaleRepository saleRepository,
                         PawCareService pawCareService,
                         PrescriptionRepository prescriptionRepository) {
        this.petRepository = petRepository;
        this.appointmentRepository = appointmentRepository;
        this.saleRepository = saleRepository;
        this.pawCareService = pawCareService;
        this.prescriptionRepository = prescriptionRepository;
    }

    public ReportSummary summarize(LocalDate start, LocalDate end, String period) {
        ReportSummary summary = new ReportSummary();
        summary.period = period;
        summary.from = start.toString();
        summary.to = end.toString();

        summary.appointmentsDone = (int) appointmentRepository.findAll().stream()
                .filter(a -> "Done".equalsIgnoreCase(a.getStatus()))
                .filter(a -> a.getCompletedAt() != null)
                .filter(a -> !a.getCompletedAt().isBefore(start) && !a.getCompletedAt().isAfter(end))
                .count();

        summary.prescriptionsDispensed = (int) prescriptionRepository.findAll().stream()
                .filter(p -> p.isDispensed() && p.getDispensedAt() != null)
                .filter(p -> !p.getDispensedAt().isBefore(start) && !p.getDispensedAt().isAfter(end))
                .count();

        summary.petsAdded = (int) petRepository.findAll().stream()
                .filter(p -> p.getCreatedAt() != null)
                .filter(p -> !p.getCreatedAt().toLocalDate().isBefore(start)
                        && !p.getCreatedAt().toLocalDate().isAfter(end))
                .count();

        summary.events = pawCareService.getOperationLogsBetween(start, end);

        petRepository.findAll().stream()
                .filter(p -> p.getCreatedAt() != null)
                .filter(p -> !p.getCreatedAt().toLocalDate().isBefore(start)
                        && !p.getCreatedAt().toLocalDate().isAfter(end))
                .forEach(p -> {
                    ReportSummary.NewPatient patient = new ReportSummary.NewPatient();
                    patient.petName = p.getName();
                    patient.ownerName = p.getOwner();
                    patient.addedAt = p.getCreatedAt().toString();
                    summary.newPatients.add(patient);
                });

        appointmentRepository.findAll().stream()
                .filter(a -> "Done".equalsIgnoreCase(a.getStatus()))
                .filter(a -> a.getCompletedAt() != null)
                .filter(a -> !a.getCompletedAt().isBefore(start) && !a.getCompletedAt().isAfter(end))
                .forEach(a -> summary.finished.add(mapFinishedAppointment(a)));

        BigDecimal total = saleRepository.sumTotalsBetween(start.atStartOfDay(), end.atTime(23, 59, 59))
                .stream()
                .map(row -> MoneyUtils.normalize((BigDecimal) row[1]))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        summary.totalProfit = total;

        return summary;
    }

    private ReportSummary.FinishedAppointment mapFinishedAppointment(Appointment appointment) {
        ReportSummary.FinishedAppointment finished = new ReportSummary.FinishedAppointment();
        finished.code = appointment.getCode();
        finished.date = appointment.getCompletedAt() != null ? appointment.getCompletedAt().toString() : "";
        finished.time = appointment.getTime();
        finished.vet = appointment.getVet();
        finished.pet = appointment.getPet() != null ? appointment.getPet().getName() : "";
        finished.owner = appointment.getOwner();

        Pet pet = appointment.getPet();
        BigDecimal total = BigDecimal.ZERO;
        if (pet != null && pet.getProcedures() != null) {
            for (Procedure procedure : pet.getProcedures()) {
                if (procedure.getPerformedAt() != null && appointment.getCompletedAt() != null
                        && procedure.getPerformedAt().isEqual(appointment.getCompletedAt())) {
                    finished.procedures.add(procedure.getName());
                    if (procedure.getCost() != null) {
                        total = total.add(procedure.getCost());
                    }
                }
            }
        }
        finished.cost = MoneyUtils.normalize(total);
        return finished;
    }
}

