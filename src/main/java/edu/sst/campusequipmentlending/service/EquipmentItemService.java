package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class EquipmentItemService {

    private final EquipmentItemRepository equipmentItemRepository;
    private final LendingDeskProfileRepository lendingDeskProfileRepository;

    public EquipmentItemService(
            EquipmentItemRepository equipmentItemRepository,
            LendingDeskProfileRepository lendingDeskProfileRepository
    ) {
        this.equipmentItemRepository = equipmentItemRepository;
        this.lendingDeskProfileRepository = lendingDeskProfileRepository;
    }

    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }
        if (request.getAssetName() == null || request.getAssetName().isBlank()) {
            throw badRequest("assetName must not be blank");
        }
        if (request.getDescription() == null || request.getDescription().isBlank()) {
            throw badRequest("description must not be blank");
        }
        if (request.getTags() == null) {
            throw badRequest("tags must not be null");
        }
        if (request.getOwnerId() == null) {
            throw badRequest("ownerId is required");
        }

        LendingDeskProfile owner = findOwner(request.getOwnerId());
        EquipmentItem item = new EquipmentItem(
                request.getAssetName(),
                request.getDescription(),
                owner
        );
        item.setTags(copyTags(request.getTags()));

        return toResponse(equipmentItemRepository.save(item));
    }

    public List<EquipmentItemResponse> findAll() {
        return equipmentItemRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public EquipmentItemResponse findById(Long id) {
        return equipmentItemRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipment item not found: " + id
                ));
    }

    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = findEntityById(id);
        if (request == null) {
            throw badRequest("Request body is required");
        }
        if (request.getAssetName() == null || request.getAssetName().isBlank()) {
            throw badRequest("assetName must not be blank");
        }
        if (request.getDescription() == null || request.getDescription().isBlank()) {
            throw badRequest("description must not be blank");
        }
        if (request.getTags() == null) {
            throw badRequest("tags must not be null");
        }
        if (request.getOwnerId() == null) {
            throw badRequest("ownerId is required");
        }

        LendingDeskProfile owner = findOwner(request.getOwnerId());
        item.setAssetName(request.getAssetName());
        item.setDescription(request.getDescription());
        item.setTags(copyTags(request.getTags()));
        item.setLendingDesk(owner);

        return toResponse(equipmentItemRepository.save(item));
    }

    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = findEntityById(id);
        if (request == null) {
            throw badRequest("Request body is required");
        }

        if (request.getAssetName() != null) {
            if (request.getAssetName().isBlank()) {
                throw badRequest("assetName must not be blank");
            }
            item.setAssetName(request.getAssetName());
        }
        if (request.getDescription() != null) {
            if (request.getDescription().isBlank()) {
                throw badRequest("description must not be blank");
            }
            item.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            item.setTags(copyTags(request.getTags()));
        }
        if (request.getOwnerId() != null) {
            item.setLendingDesk(findOwner(request.getOwnerId()));
        }

        return toResponse(equipmentItemRepository.save(item));
    }

    public List<EquipmentItemResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw badRequest("tag must not be blank");
        }

        String normalizedTag = tag.trim().toLowerCase(Locale.ROOT);
        return equipmentItemRepository.findAll().stream()
                .filter(item -> item.getTags().stream()
                        .anyMatch(itemTag -> itemTag != null
                                && itemTag.toLowerCase(Locale.ROOT).equals(normalizedTag)))
                .map(this::toResponse)
                .toList();
    }

    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        LendingDeskProfile owner = findOwner(ownerId);
        return equipmentItemRepository.findAll().stream()
                .filter(item -> item.getLendingDesk() != null
                        && item.getLendingDesk().getId().equals(owner.getId()))
                .map(this::toResponse)
                .toList();
    }

    private EquipmentItem findEntityById(Long id) {
        return equipmentItemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipment item not found: " + id
                ));
    }

    private LendingDeskProfile findOwner(Long ownerId) {
        if (ownerId == null) {
            throw badRequest("ownerId is required");
        }
        return lendingDeskProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lending desk owner not found: " + ownerId
                ));
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private Set<String> copyTags(Set<String> tags) {
        return tags == null ? new HashSet<>() : new HashSet<>(tags);
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        EquipmentItemResponse response = new EquipmentItemResponse();
        response.setId(item.getId());
        response.setAssetName(item.getAssetName());
        response.setDescription(item.getDescription());
        response.setTags(copyTags(item.getTags()));
        response.setOwnerId(item.getLendingDesk() == null ? null : item.getLendingDesk().getId());
        return response;
    }
}
