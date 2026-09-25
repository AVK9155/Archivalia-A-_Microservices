package com.archivalia.fine.repository;

import com.archivalia.fine.model.Fine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FineRepository extends JpaRepository<Fine, Long> {

    List<Fine> findByUserId(String userId);

    List<Fine> findByUserIdAndStatus(String userId, Fine.FineStatus status);

    @Query("SELECT SUM(f.amount) FROM Fine f WHERE f.userId = :userId AND f.status = 'PENDING'")
    Double getTotalPendingFines(String userId);

    List<Fine> findByStatus(Fine.FineStatus status);
}
