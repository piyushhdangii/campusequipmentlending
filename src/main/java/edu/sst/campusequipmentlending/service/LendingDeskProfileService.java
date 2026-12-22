package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository lendingDeskProfileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository lendingDeskProfileRepository) {
        this.lendingDeskProfileRepository = lendingDeskProfileRepository;
    }

    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        validateCreate(request);
        validateUniqueEmail(request.getEmail(), null);

        LendingDeskProfile profile = new LendingDeskProfile(
                request.getDeskName(),
                request.getEmail(),
                request.getEquipmentSummary()
        );
        profile.setTags(copyTags(request.getTags()));

        return toResponse(lendingDeskProfileRepository.save(profile));
    }

    public List<LendingDeskProfileResponse> findAll() {
        return lendingDeskProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public LendingDeskProfileResponse findById(Long id) {
        return lendingDeskProfileRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lending desk profile not found: " + id
                ));
    }

    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = findEntityById(id);
        validateReplace(request);
        validateUniqueEmail(request.getEmail(), id);

        profile.setDeskName(request.getDeskName());
        profile.setEmail(request.getEmail());
        profile.setEquipmentSummary(request.getEquipmentSummary());
        profile.setTags(copyTags(request.getTags()));

        return toResponse(lendingDeskProfileRepository.save(profile));
    }

    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = findEntityById(id);

        if (request.getDeskName() != null) {
            if (request.getDeskName().isBlank()) {
                throw badRequest("deskName must not be blank");
            }
            profile.setDeskName(request.getDeskName());
        }
        if (request.getEmail() != null) {
            validateEmail(request.getEmail());
            validateUniqueEmail(request.getEmail(), id);
            profile.setEmail(request.getEmail());
        }
        if (request.getEquipmentSummary() != null) {
            profile.setEquipmentSummary(request.getEquipmentSummary());
        }
        if (request.getTags() != null) {
            profile.setTags(copyTags(request.getTags()));
        }

        return toResponse(lendingDeskProfileRepository.save(profile));
    }

    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw badRequest("tag must not be blank");
        }

        String normalizedTag = tag.trim().toLowerCase(Locale.ROOT);
        return lendingDeskProfileRepository.findAll().stream()
                .filter(profile -> profile.getTags().stream()
                        .anyMatch(profileTag -> profileTag != null
                                && profileTag.toLowerCase(Locale.ROOT).equals(normalizedTag)))
                .map(this::toResponse)
                .toList();
    }

    private LendingDeskProfile findEntityById(Long id) {
        return lendingDeskProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lending desk profile not found: " + id
                ));
    }

    private void validateCreate(LendingDeskProfileCreateRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }
        if (request.getDeskName() == null || request.getDeskName().isBlank()) {
            throw badRequest("deskName must not be blank");
        }
        validateEmail(request.getEmail());
        if (request.getEquipmentSummary() == null || request.getEquipmentSummary().isBlank()) {
            throw badRequest("equipmentSummary must not be blank");
        }
        if (request.getTags() == null) {
            throw badRequest("tags must not be null");
        }
    }

    private void validateReplace(LendingDeskProfileReplaceRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }
        if (request.getDeskName() == null || request.getDeskName().isBlank()) {
            throw badRequest("deskName must not be blank");
        }
        validateEmail(request.getEmail());
        if (request.getEquipmentSummary() == null || request.getEquipmentSummary().isBlank()) {
            throw badRequest("equipmentSummary must not be blank");
        }
        if (request.getTags() == null) {
            throw badRequest("tags must not be null");
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw badRequest("email must be a valid email address");
        }
    }

    private void validateUniqueEmail(String email, Long excludedId) {
        boolean duplicate = lendingDeskProfileRepository.findAll().stream()
                .anyMatch(profile -> !profile.getId().equals(excludedId)
                        && profile.getEmail().equalsIgnoreCase(email));
        if (duplicate) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A lending desk profile with this email already exists"
            );
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private Set<String> copyTags(Set<String> tags) {
        return tags == null ? new HashSet<>() : new HashSet<>(tags);
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        LendingDeskProfileResponse response = new LendingDeskProfileResponse();
        response.setId(profile.getId());
        response.setDeskName(profile.getDeskName());
        response.setEmail(profile.getEmail());
        response.setEquipmentSummary(profile.getEquipmentSummary());
        response.setTags(copyTags(profile.getTags()));
        return response;
    }
}
