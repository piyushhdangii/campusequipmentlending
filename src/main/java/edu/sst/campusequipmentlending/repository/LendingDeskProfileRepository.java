package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {
}
