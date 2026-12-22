package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {

    Optional<LendingDeskProfile> findByEmailIgnoreCase(String email);

    @Query("""
            SELECT DISTINCT profile
            FROM LendingDeskProfile profile
            JOIN profile.tags tag
            WHERE LOWER(tag) = LOWER(:tag)
            """)
    List<LendingDeskProfile> findDistinctByTag(@Param("tag") String tag);
}
