package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    @Query("""
            SELECT DISTINCT item
            FROM EquipmentItem item
            JOIN item.tags tag
            WHERE LOWER(tag) = LOWER(:tag)
            """)
    List<EquipmentItem> findDistinctByTag(@Param("tag") String tag);

    List<EquipmentItem> findByLendingDesk_Id(Long ownerId);
}
