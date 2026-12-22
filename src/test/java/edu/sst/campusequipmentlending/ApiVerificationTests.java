package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.controller.EquipmentItemController;
import edu.sst.campusequipmentlending.controller.LendingDeskProfileController;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiVerificationTests {

    private LendingDeskProfileRepository profileRepository;
    private EquipmentItemRepository itemRepository;
    private MockMvc mockMvc;
    private LendingDeskProfile profile;
    private EquipmentItem item;

    @BeforeEach
    void setUp() {
        profileRepository = mock(LendingDeskProfileRepository.class);
        itemRepository = mock(EquipmentItemRepository.class);

        LendingDeskProfileService profileService = new LendingDeskProfileService(profileRepository);
        EquipmentItemService itemService = new EquipmentItemService(itemRepository, profileRepository);

        mockMvc = MockMvcBuilders.standaloneSetup(
                new LendingDeskProfileController(profileService),
                new EquipmentItemController(itemService)
        ).build();

        profile = new LendingDeskProfile(
                "Media Lab Lending Desk",
                "media-desk@example.test",
                "Camera and audio equipment"
        );
        profile.setId(10L);
        profile.setTags(Set.of("media"));

        item = new EquipmentItem(
                "Camera CAM-014",
                "Mirrorless camera kit with battery and bag",
                profile
        );
        item.setId(20L);
        item.setTags(Set.of("camera"));
    }

    @Test
    void profileCreateAndGetUseDtosAndPersistedId() throws Exception {
        when(profileRepository.findByEmailIgnoreCase("media-desk@example.test"))
                .thenReturn(Optional.empty());
        when(profileRepository.save(any(LendingDeskProfile.class))).thenAnswer(invocation -> {
            LendingDeskProfile saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });
        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));

        mockMvc.perform(post("/api/profiles")
                        .contentType("application/json")
                        .content("""
                                {
                                  "deskName": "Media Lab Lending Desk",
                                  "email": "media-desk@example.test",
                                  "equipmentSummary": "Camera and audio equipment",
                                  "tags": ["media"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.tags[0]").value("media"));

        mockMvc.perform(get("/api/profiles/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("media-desk@example.test"));
    }

    @Test
    void profilePatchPreservesUnspecifiedFieldsAndIgnoresNull() throws Exception {
        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any(LendingDeskProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(patch("/api/profiles/10")
                        .contentType("application/json")
                        .content("""
                                {"equipmentSummary":"Camera, audio and video equipment"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera, audio and video equipment"))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));

        mockMvc.perform(patch("/api/profiles/10")
                        .contentType("application/json")
                        .content("""
                                {"email":null,"tags":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("media"));
    }

    @Test
    void profileTagSearchAndMissingRecordBehaveCorrectly() throws Exception {
        when(profileRepository.findDistinctByTag("media")).thenReturn(List.of(profile));
        when(profileRepository.findDistinctByTag("MEDIA")).thenReturn(List.of(profile));
        when(profileRepository.findDistinctByTag("med")).thenReturn(List.of());
        when(profileRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/profiles/search").param("tag", "media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
        mockMvc.perform(get("/api/profiles/search").param("tag", "MEDIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
        mockMvc.perform(get("/api/profiles/search").param("tag", "med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/profiles/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void profileDuplicateEmailAndInvalidEmailReturnConflictOrBadRequest() throws Exception {
        when(profileRepository.findByEmailIgnoreCase("media-desk@example.test"))
                .thenReturn(Optional.of(profile));

        mockMvc.perform(post("/api/profiles")
                        .contentType("application/json")
                        .content("""
                                {
                                  "deskName": "Duplicate Desk",
                                  "email": "media-desk@example.test",
                                  "equipmentSummary": "Equipment",
                                  "tags": ["media"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/profiles")
                        .contentType("application/json")
                        .content("""
                                {
                                  "deskName": "Invalid Desk",
                                  "email": "not-an-email",
                                  "equipmentSummary": "Equipment",
                                  "tags": ["media"]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void equipmentCreateGetOwnerAndPatchUseDtoAndPreserveOwner() throws Exception {
        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(itemRepository.save(any(EquipmentItem.class))).thenAnswer(invocation -> {
            EquipmentItem saved = invocation.getArgument(0);
            saved.setId(20L);
            return saved;
        });
        when(itemRepository.findById(20L)).thenReturn(Optional.of(item));
        when(itemRepository.findByLendingDesk_Id(10L)).thenReturn(List.of(item));

        mockMvc.perform(post("/api/listings")
                        .contentType("application/json")
                        .content("""
                                {
                                  "assetName": "Camera CAM-014",
                                  "description": "Mirrorless camera kit with battery and bag",
                                  "tags": ["camera"],
                                  "ownerId": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.ownerId").value(10))
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));

        mockMvc.perform(get("/api/listings/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(10));

        mockMvc.perform(get("/api/listings/by-owner/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ownerId").value(10));

        mockMvc.perform(patch("/api/listings/20")
                        .contentType("application/json")
                        .content("""
                                {"description":"Updated mirrorless camera kit","ownerId":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated mirrorless camera kit"))
                .andExpect(jsonPath("$.ownerId").value(10));
    }

    @Test
    void equipmentSearchOwnerAndMissingRecordBehaveCorrectly() throws Exception {
        when(itemRepository.findDistinctByTag("camera")).thenReturn(List.of(item));
        when(itemRepository.findDistinctByTag("CAMERA")).thenReturn(List.of(item));
        when(itemRepository.findDistinctByTag("cam")).thenReturn(List.of());
        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(profileRepository.findById(999L)).thenReturn(Optional.empty());
        when(itemRepository.findByLendingDesk_Id(10L)).thenReturn(List.of(item));
        when(itemRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/listings/search").param("tag", "camera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ownerId").value(10));
        mockMvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20));
        mockMvc.perform(get("/api/listings/search").param("tag", "cam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/listings/by-owner/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ownerId").value(10));
        mockMvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidEquipmentCreateAndMissingOwnerReturnBadRequestOrNotFound() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType("application/json")
                        .content("""
                                {
                                  "description": "Missing asset name",
                                  "tags": ["camera"],
                                  "ownerId": 10
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType("application/json")
                        .content("""
                                {
                                  "assetName": "Camera",
                                  "description": "Missing owner",
                                  "tags": ["camera"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        when(profileRepository.findById(999L)).thenReturn(Optional.empty());
        mockMvc.perform(post("/api/listings")
                        .contentType("application/json")
                        .content("""
                                {
                                  "assetName": "Camera",
                                  "description": "Unknown owner",
                                  "tags": ["camera"],
                                  "ownerId": 999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void profilePutPreservesGeneratedIdAndEquipmentPutChangesOwner() throws Exception {
        LendingDeskProfile secondProfile = new LendingDeskProfile(
                "Second Desk",
                "second@example.test",
                "Second summary"
        );
        secondProfile.setId(11L);

        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(profileRepository.findByEmailIgnoreCase("new-desk@example.test")).thenReturn(Optional.empty());
        when(profileRepository.save(any(LendingDeskProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(itemRepository.findById(20L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(EquipmentItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(profileRepository.findById(11L)).thenReturn(Optional.of(secondProfile));

        mockMvc.perform(put("/api/profiles/10")
                        .contentType("application/json")
                        .content("""
                                {
                                  "deskName": "New Desk",
                                  "email": "new-desk@example.test",
                                  "equipmentSummary": "New summary",
                                  "tags": ["video"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.deskName").value("New Desk"));

        mockMvc.perform(put("/api/listings/20")
                        .contentType("application/json")
                        .content("""
                                {
                                  "assetName": "Replacement Camera",
                                  "description": "Replacement description",
                                  "tags": ["video"],
                                  "ownerId": 11
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.ownerId").value(11));
    }
}
