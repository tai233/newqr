package com.factory.andon.repo;

import java.util.stream.Collectors;
import java.util.function.Function;
import java.util.Map;
import java.util.Locale;
import com.factory.andon.model.Technician;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {
    Optional<Technician> findByEmpCodeIgnoreCase(String empCode);

    List<Technician> findAllByOrderByFullNameAsc();

    
    List<Technician> findByEmpCodeContainingIgnoreCaseOrFullNameContainingIgnoreCaseOrderByFullNameAsc(
        String code, String name, Pageable page);

    default List<Technician> search(String keyword) {
        return findByEmpCodeContainingIgnoreCaseOrFullNameContainingIgnoreCaseOrderByFullNameAsc(
            keyword, keyword, Pageable.unpaged());
    }

    default Map<String, Technician> mapByCode() {
        return findAll().stream().collect(Collectors.toMap(
            t -> t.getEmpCode().toLowerCase(Locale.ROOT), Function.identity(), (a, b) -> b));
    }
}
