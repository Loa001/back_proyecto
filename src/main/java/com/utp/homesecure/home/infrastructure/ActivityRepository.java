package com.utp.homesecure.home.infrastructure;

import com.utp.homesecure.home.domain.Severity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ActivityRepository extends JpaRepository<ActivityEntity, Long> {
    Page<ActivityEntity> findByHomeAccountIdAndSeverityInAndOccurredAtBetween(
            String home, Collection<Severity> severities, Instant from, Instant to, Pageable page);

    List<ActivityEntity> findByHomeAccountIdAndOccurredAtGreaterThanEqual(String home, Instant from);

    List<ActivityEntity> findTop5ByHomeAccountIdOrderByOccurredAtDescIdDesc(String home);
}
