package com.factory.andon.repo;

import com.factory.andon.model.RepairPhoto;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<RepairPhoto, Long> {
    List<RepairPhoto> findByDraftTokenOrderById(String draftToken);
    List<RepairPhoto> findByRecordIdOrderById(Long recordId);
    List<RepairPhoto> findByRecordIdInOrderById(Collection<Long> recordIds);
}
