package com.factory.andon.repo;

import com.factory.andon.model.RepairDraft;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DraftRepository extends JpaRepository<RepairDraft, String> {
    List<RepairDraft> findByUsernameAndQrNameAndStartTimeAfterOrderByStartTimeDesc(
        String username, String qrName, LocalDateTime after);

    List<RepairDraft> findByStartTimeBefore(LocalDateTime before);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from RepairDraft d where d.token = :token")
    Optional<RepairDraft> lock(@Param("token") String token);
}
