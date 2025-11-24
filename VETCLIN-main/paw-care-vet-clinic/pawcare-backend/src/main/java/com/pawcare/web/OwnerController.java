package com.pawcare.web;

import com.pawcare.entity.Owner;
import com.pawcare.service.OwnerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/owners")
public class OwnerController {

    private final OwnerService ownerService;

    public OwnerController(OwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @GetMapping
    public List<Owner> list() {
        return ownerService.list();
    }

    @GetMapping("/{id}")
    public Owner get(@PathVariable Long id) {
        return ownerService.get(id);
    }

    @GetMapping("/search")
    public List<Owner> search(@RequestParam(name = "q", required = false) String term) {
        return ownerService.search(term);
    }

    @PostMapping
    public Owner create(@Valid @RequestBody Owner owner) {
        return ownerService.create(owner);
    }

    @PutMapping("/{id}")
    public Owner update(@PathVariable Long id, @Valid @RequestBody Owner owner) {
        return ownerService.update(id, owner);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ownerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

