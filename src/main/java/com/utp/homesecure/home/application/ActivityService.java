package com.utp.homesecure.home.application;

import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.home.infrastructure.ActivityEntity;
import com.utp.homesecure.home.infrastructure.ActivityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class ActivityService {
    private final ActivityRepository repository;

    public ActivityService(ActivityRepository repository) { this.repository = repository; }

    public void record(String home, String category, Severity severity, String title, String source,
                       Long incidentId, Long deviceId) {
        ActivityEntity entry = new ActivityEntity();
        entry.setHomeAccountId(home);
        entry.setCategory(category);
        entry.setSeverity(severity);
        entry.setTitle(cut(title));
        entry.setSource(cut(source));
        entry.setIncidentId(incidentId);
        entry.setDeviceId(deviceId);
        entry.setOccurredAt(Instant.now());
        repository.save(entry);
    }

    private static String cut(String text) {
        return text.length() <= 200 ? text : text.substring(0, 200);
    }
}
