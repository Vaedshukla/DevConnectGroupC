package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final DtoMapper dtoMapper;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, DtoMapper dtoMapper) {
        this.developerRepository = developerRepository;
        this.dtoMapper = dtoMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(dtoMapper::toDeveloperResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id)
                .map(dtoMapper::toDeveloperResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDevelopersBySkill(String skill, String name) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'skill' is required");
        }
        String trimmedSkill = skill.trim();
        List<Developer> matches = (name != null && !name.isBlank())
                ? developerRepository.getDevelopersBySkillAndName(trimmedSkill, name.trim())
                : developerRepository.getDeveloperBySkill(trimmedSkill);
        return matches.stream()
                .map(dtoMapper::toDeveloperResponse)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        String name = dtoMapper.requireNonBlank(request.getName(), "name");
        String email = dtoMapper.requireNonBlank(request.getEmail(), "email");
        String phoneNumber = dtoMapper.requireNonBlank(request.getPhoneNumber(), "phoneNumber");
        String bio = dtoMapper.requireNonBlank(request.getBio(), "bio");

        if (developerRepository.existsByEmailIgnoreCase(email)
                || developerRepository.existsByPhoneNumber(phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A developer with the given email or phoneNumber already exists"
            );
        }

        Developer developer = new Developer();
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phoneNumber);
        developer.setBio(bio);
        developer.setCity(dtoMapper.normalizeOptionalText(request.getCity()));
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(dtoMapper.normalizeOptionalText(request.getGithubUrl()));
        developer.setLinkedInURL(dtoMapper.normalizeOptionalText(request.getLinkedInUrl()));
        developer.setSkills(dtoMapper.resolveSkills(request.getSkills()));

        Developer saved = developerRepository.save(developer);
        return dtoMapper.toDeveloperResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, UpdateDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Developer not found with id: " + id
                ));

        String name = dtoMapper.requireNonBlank(request.getName(), "name");
        String email = dtoMapper.requireNonBlank(request.getEmail(), "email");
        String phoneNumber = dtoMapper.requireNonBlank(request.getPhoneNumber(), "phoneNumber");
        String bio = dtoMapper.requireNonBlank(request.getBio(), "bio");

        if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)
                || developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer with the given email or phoneNumber already exists"
            );
        }

        existing.setName(name);
        existing.setEmail(email);
        existing.setPhoneNumber(phoneNumber);
        existing.setBio(bio);
        existing.setCity(dtoMapper.normalizeOptionalText(request.getCity()));
        existing.setYearsOfExperience(request.getYearsOfExperience());
        existing.setGithubInURL(dtoMapper.normalizeOptionalText(request.getGithubUrl()));
        existing.setLinkedInURL(dtoMapper.normalizeOptionalText(request.getLinkedInUrl()));
        existing.setSkills(dtoMapper.resolveSkills(request.getSkills()));

        Developer saved = developerRepository.save(existing);
        return dtoMapper.toDeveloperResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Developer not found with id: " + id
                ));

        if (request.getName() != null) {
            existing.setName(dtoMapper.requireNonBlank(request.getName(), "name"));
        }
        if (request.getEmail() != null) {
            String email = dtoMapper.requireNonBlank(request.getEmail(), "email");
            if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another developer with the given email already exists"
                );
            }
            existing.setEmail(email);
        }
        if (request.getPhoneNumber() != null) {
            String phone = dtoMapper.requireNonBlank(request.getPhoneNumber(), "phoneNumber");
            if (developerRepository.existsByPhoneNumberAndIdNot(phone, id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another developer with the given phoneNumber already exists"
                );
            }
            existing.setPhoneNumber(phone);
        }
        if (request.getBio() != null) {
            existing.setBio(dtoMapper.requireNonBlank(request.getBio(), "bio"));
        }
        if (request.getCity() != null) {
            existing.setCity(dtoMapper.normalizeOptionalText(request.getCity()));
        }
        if (request.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUrl() != null) {
            existing.setGithubInURL(dtoMapper.normalizeOptionalText(request.getGithubUrl()));
        }
        if (request.getLinkedInUrl() != null) {
            existing.setLinkedInURL(dtoMapper.normalizeOptionalText(request.getLinkedInUrl()));
        }
        if (request.getSkills() != null) {
            existing.setSkills(dtoMapper.resolveSkills(request.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return dtoMapper.toDeveloperResponse(saved);
    }
}
