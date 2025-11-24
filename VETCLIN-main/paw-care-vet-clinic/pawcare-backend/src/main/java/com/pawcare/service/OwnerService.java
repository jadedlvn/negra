package com.pawcare.service;

import com.pawcare.entity.Owner;
import com.pawcare.repository.OwnerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class OwnerService {

    private final OwnerRepository ownerRepository;

    public OwnerService(OwnerRepository ownerRepository) {
        this.ownerRepository = ownerRepository;
    }

    public List<Owner> list() {
        return ownerRepository.findAll();
    }

    public Owner get(Long id) {
        return ownerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found"));
    }

    public List<Owner> search(String term) {
        return ownerRepository.search(term == null ? "" : term);
    }

    public Owner create(Owner owner) {
        return ownerRepository.save(owner);
    }

    public Owner update(Long id, Owner owner) {
        Owner existing = get(id);
        existing.setFullName(owner.getFullName());
        existing.setPhone(owner.getPhone());
        existing.setEmail(owner.getEmail());
        existing.setAddress(owner.getAddress());
        return ownerRepository.save(existing);
    }

    public void delete(Long id) {
        ownerRepository.deleteById(id);
    }
}

