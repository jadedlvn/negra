package com.pawcare.web;

import com.pawcare.dto.ReportSummary;
import com.pawcare.entity.*;
import com.pawcare.service.PdfService;
import com.pawcare.service.PawCareService;
import com.pawcare.service.ReportService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiControllers {

    private final PawCareService pawCareService;
    private final ReportService reportService;
    private final PdfService pdfService;
    private final String uploadDir;

    public ApiControllers(
            PawCareService pawCareService,
            ReportService reportService,
            PdfService pdfService,
            @Value("${pawcare.upload-dir:uploads}") String uploadDir
    ) {
        this.pawCareService = pawCareService;
        this.reportService = reportService;
        this.pdfService = pdfService;
        this.uploadDir = (uploadDir == null || uploadDir.isBlank()) ? "uploads" : uploadDir;
        new File(this.uploadDir).mkdirs();
    }

    /* --------- Pets --------- */
    @GetMapping("/pets")
    public List<Pet> listPets(){ return pawCareService.getAllPets(); }

    @GetMapping("/pets/{id}")
    public ResponseEntity<Pet> getPet(@PathVariable("id") long id) {
        return pawCareService.getPetById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/pets")
    public Pet createPet(@RequestBody Pet p){
        if (p.getProcedures() == null) p.setProcedures(new ArrayList<>());
        return pawCareService.savePet(p);
    }

    @PutMapping("/pets/{id}")
    public ResponseEntity<?> updatePet(@PathVariable("id") long id,
                                       @RequestBody Pet pet) {

        // If no pet with this id exists, return 404
        if (pawCareService.getPetById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        // Make sure procedures list is never null
        if (pet.getProcedures() == null) {
            pet.setProcedures(new ArrayList<>());
        }

        // Delegate to the service and return the updated pet
        return ResponseEntity.ok(pawCareService.updatePet(id, pet));
    }


    @DeleteMapping("/pets/{id}")
    public ResponseEntity<Void> deletePet(@PathVariable long id){
        if (pawCareService.getPetById(id).isEmpty()) return ResponseEntity.notFound().build();
        pawCareService.deletePet(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value="/pets/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String,String>> uploadPhoto(@PathVariable long id,
                      @RequestPart("file") MultipartFile file) throws IOException {
        Pet pet = pawCareService.getPetById(id).orElse(null);
        if (pet == null) return ResponseEntity.notFound().build();

        String filename = System.currentTimeMillis() + "_" +
                StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
        Path dest = Path.of(uploadDir, filename);
        Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
        pet.setPhoto("/uploads/" + filename);
        pawCareService.updatePet(id, pet);
        return ResponseEntity.ok(Map.of("url", pet.getPhoto()));
    }

    @PostMapping("/pets/{id}/procedures")
    public ResponseEntity<Pet> addProcedure(@PathVariable long id, @RequestBody Procedure proc){
        try {
            Pet pet = pawCareService.addProcedureToPet(id, proc);
            return ResponseEntity.ok(pet);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/pets/{petId}/procedures/{procedureId}")
    public ResponseEntity<Procedure> updateProcedure(@PathVariable long petId,
                                                     @PathVariable long procedureId,
                                                     @RequestBody Procedure body) {
        try {
            Procedure updated = pawCareService.updateProcedure(petId, procedureId, body);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/pets/{petId}/procedures/{procedureId}")
    public ResponseEntity<Void> deleteProcedure(@PathVariable long petId,
                                                @PathVariable long procedureId) {
        try {
            pawCareService.deleteProcedure(petId, procedureId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /* --------- Appointments --------- */
    @GetMapping("/appointments")
    public List<Appointment> listAppointments(
            @RequestParam(name = "vet", required = false) String vet,
            @RequestParam(name = "unassigned", required = false) Boolean unassigned) {

        List<Appointment> all = pawCareService.getAllAppointments();
        if (vet != null && !vet.isBlank()) {
            all = all.stream().filter(a -> vet.equalsIgnoreCase(Objects.toString(a.getVet(), ""))).toList();
        }
        if (Boolean.TRUE.equals(unassigned)) {
            all = all.stream().filter(a -> a.getVet()==null || a.getVet().isBlank()).toList();
        }
        return all;
    }

    @GetMapping("/appointments/{id}")
    public ResponseEntity<Appointment> getAppointment(@PathVariable long id) {
        return pawCareService.getAppointmentById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/appointments")
    public Appointment createAppt(@RequestBody Appointment a){ return pawCareService.saveAppointment(a); }

    @PostMapping("/appointments/{id}/approve")
    public ResponseEntity<Appointment> approve(@PathVariable("id") long id) {
        try {
            Appointment appointment = pawCareService.approveAppointment(id);
            return ResponseEntity.ok(appointment);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/appointments/{id}/done")
    public ResponseEntity<Appointment> done(@PathVariable("id") long id) {
        try {
            Appointment appointment = pawCareService.markAppointmentDone(id);
            return ResponseEntity.ok(appointment);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/appointments/{id}")
    public ResponseEntity<Void> deleteAppt(@PathVariable("id") long id) {
        if (pawCareService.getAppointmentById(id).isEmpty()) return ResponseEntity.notFound().build();
        pawCareService.deleteAppointment(id);
        return ResponseEntity.noContent().build();
    }

    /* --------- Prescriptions --------- */
    @GetMapping("/prescriptions")
    public List<Prescription> listRx(){ return pawCareService.getAllPrescriptions(); }

    @GetMapping("/prescriptions/{id}")
    public ResponseEntity<Prescription> getRx(@PathVariable long id) {
        return pawCareService.getPrescriptionById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/prescriptions")
    public Prescription createRx(@RequestBody Prescription r){ return pawCareService.savePrescription(r); }

    @PutMapping("/prescriptions/{id}")
    public ResponseEntity<Prescription> updateRx(@PathVariable long id, @RequestBody Prescription body) {
        if (pawCareService.getPrescriptionById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(pawCareService.updatePrescription(id, body));
    }

    @DeleteMapping("/prescriptions/{id}")
    public ResponseEntity<Void> deleteRx(@PathVariable long id) {
        if (pawCareService.getPrescriptionById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        pawCareService.deletePrescription(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/prescriptions/{id}/dispense")
    public ResponseEntity<Prescription> dispense(@PathVariable long id){
        try {
            Prescription prescription = pawCareService.dispensePrescription(id);
            return ResponseEntity.ok(prescription);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/prescriptions/{id}/archive")
    public ResponseEntity<Prescription> archive(@PathVariable long id,
                                                @RequestParam(defaultValue = "true") boolean archived) {
        try {
            return ResponseEntity.ok(pawCareService.archivePrescription(id, archived));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /* --------- Users --------- */
    @GetMapping("/users")
    public List<User> listUsers(){ return pawCareService.getAllUsers(); }

    @GetMapping("/users/{id}")
    public ResponseEntity<User> getUser(@PathVariable long id) {
        return pawCareService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/users")
    public User createUser(@RequestBody User u){ return pawCareService.saveUser(u); }

    @PutMapping("/users/{id}")
    public ResponseEntity<User> updateUser(@PathVariable long id, @RequestBody User u){
        if (pawCareService.getUserById(id).isEmpty()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(pawCareService.updateUser(id, u));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable long id){
        if (pawCareService.getUserById(id).isEmpty()) return ResponseEntity.notFound().build();
        pawCareService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    /* --------- Reports & Ops --------- */
    @GetMapping("/ops/log")
    public List<OperationLog> opsLog(
            @RequestParam String from,
            @RequestParam String to
    ){
        LocalDate f = LocalDate.parse(from);
        LocalDate t = LocalDate.parse(to);
        return pawCareService.getOperationLogsBetween(f, t);
    }

    @GetMapping("/reports/summary")
    public ReportSummary summary(@RequestParam String period,
                                 @RequestParam(required=false) String from,
                                 @RequestParam(required=false) String to){
        LocalDate today = LocalDate.now();
        LocalDate start, end;

        switch (period) {
            case "day" -> { start = today; end = today; }
            case "week" -> { start = today.minusDays(6); end = today; }
            case "month" -> { start = today.withDayOfMonth(1); end = today; }
            case "custom" -> {
                start = LocalDate.parse(Objects.requireNonNull(from));
                end   = LocalDate.parse(Objects.requireNonNull(to));
            }
            default -> throw new IllegalArgumentException("Invalid period");
        }

        return reportService.summarize(start, end, period);
    }

    @GetMapping(value = "/prescriptions/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPrescriptionPdf(@PathVariable long id) {
        return pawCareService.getPrescriptionById(id)
                .map(p -> {
                    byte[] pdf = pdfService.buildPrescriptionPdf(p);
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION,
                                    "attachment; filename=Prescription_" + p.getPet() + "_" + p.getDate() + ".pdf")
                            .body(pdf);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
