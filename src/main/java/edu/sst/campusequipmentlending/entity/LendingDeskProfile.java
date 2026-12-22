package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "lending_desk_profiles")
public class LendingDeskProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String deskName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String equipmentSummary;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "lending_desk_profile_tags",
            joinColumns = @JoinColumn(name = "lending_desk_profile_id")
    )
    @Column(name = "tag", nullable = false)
    private Set<String> tags = new HashSet<>();

    @OneToMany(mappedBy = "lendingDesk")
    @JsonIgnore
    private Set<EquipmentItem> equipmentItems = new HashSet<>();

    public LendingDeskProfile() {
    }

    public LendingDeskProfile(String deskName, String email, String equipmentSummary) {
        this.deskName = deskName;
        this.email = email;
        this.equipmentSummary = equipmentSummary;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        this.deskName = deskName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = equipmentSummary;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Set<EquipmentItem> getEquipmentItems() {
        return equipmentItems;
    }

    public void setEquipmentItems(Set<EquipmentItem> equipmentItems) {
        this.equipmentItems = equipmentItems;
    }

    public void addEquipmentItem(EquipmentItem equipmentItem) {
        equipmentItems.add(equipmentItem);
        equipmentItem.setLendingDesk(this);
    }

    public void removeEquipmentItem(EquipmentItem equipmentItem) {
        equipmentItems.remove(equipmentItem);
        equipmentItem.setLendingDesk(null);
    }
}
