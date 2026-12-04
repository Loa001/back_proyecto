package com.utp.homesecure.home.interfaces;

import com.utp.homesecure.home.domain.Severity;
import com.utp.homesecure.home.infrastructure.ActivityEntity;
import com.utp.homesecure.home.infrastructure.ActivityRepository;
import com.utp.homesecure.monitoring.domain.enums.IncidentStatus;
import com.utp.homesecure.monitoring.domain.repositories.IncidentRepository;
import com.utp.homesecure.security.application.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/events")
@Transactional(readOnly = true)
public class EventController {

    public record EventView(Long id, String category, String title, String source, Severity severity,
                            Instant occurredAt, Long incidentId, IncidentStatus incidentStatus) {}
    public record EventPage(List<EventView> items, int page, int totalPages, long total) {}
    public record Day(LocalDate date, long high, long medium, long low, long info) {}
    public record Summary(List<Day> days, long high, long medium, long low, long info, long total) {}

    private final ActivityRepository activity;
    private final IncidentRepository incidents;
    private final CurrentUser current;
    private final ZoneId zone;

    public EventController(ActivityRepository activity, IncidentRepository incidents, CurrentUser current,
                           @Value("${homesecure.timezone}") String zone) {
        this.activity = activity;
        this.incidents = incidents;
        this.current = current;
        this.zone = ZoneId.of(zone);
    }

    @GetMapping
    public EventPage list(@RequestParam(required = false) Severity severity,
                          @RequestParam(required = false) String date,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "20") int size) {
        String home = current.requireController().getHomeAccountId();
        Instant from = Instant.EPOCH;
        Instant to = Instant.now().plus(Duration.ofDays(1));
        if (date != null && !date.isBlank()) {
            LocalDate day;
            try {
                day = LocalDate.parse(date);
            } catch (java.time.format.DateTimeParseException ex) {
                throw new IllegalArgumentException("La fecha no es válida");
            }
            from = day.atStartOfDay(zone).toInstant();
            to = day.plusDays(1).atStartOfDay(zone).toInstant().minusMillis(1);
        }
        Page<ActivityEntity> result = activity.findByHomeAccountIdAndSeverityInAndOccurredAtBetween(
                home, severity == null ? List.of(Severity.values()) : List.of(severity), from, to,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 500),
                        Sort.by(Sort.Direction.DESC, "occurredAt", "id")));
        return new EventPage(result.getContent().stream().map(this::view).toList(),
                result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    @GetMapping("/summary")
    public Summary summary(@RequestParam(defaultValue = "7") int days) {
        String home = current.requireController().getHomeAccountId();
        int range = Math.clamp(days, 1, 90);
        LocalDate first = LocalDate.now(zone).minusDays(range - 1L);
        Map<LocalDate, long[]> counts = new LinkedHashMap<>();
        for (int i = 0; i < range; i++) counts.put(first.plusDays(i), new long[4]);
        long[] totals = new long[4];
        for (ActivityEntity e : activity.findByHomeAccountIdAndOccurredAtGreaterThanEqual(
                home, first.atStartOfDay(zone).toInstant())) {
            long[] day = counts.get(LocalDate.ofInstant(e.getOccurredAt(), zone));
            if (day == null) continue;
            day[e.getSeverity().ordinal()]++;
            totals[e.getSeverity().ordinal()]++;
        }
        return new Summary(counts.entrySet().stream()
                .map(d -> new Day(d.getKey(), d.getValue()[0], d.getValue()[1], d.getValue()[2], d.getValue()[3]))
                .toList(),
                totals[0], totals[1], totals[2], totals[3], Arrays.stream(totals).sum());
    }

    private EventView view(ActivityEntity e) {
        IncidentStatus status = e.getIncidentId() == null ? null
                : incidents.findById(e.getIncidentId()).map(i -> i.getStatus()).orElse(null);
        return new EventView(e.getId(), e.getCategory(), e.getTitle(), e.getSource(), e.getSeverity(),
                e.getOccurredAt(), e.getIncidentId(), status);
    }
}
