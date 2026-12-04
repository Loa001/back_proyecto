package com.utp.homesecure.home.interfaces;

import com.utp.homesecure.home.domain.RuleAction;
import com.utp.homesecure.home.domain.RuleCondition;
import com.utp.homesecure.home.domain.RuleSchedule;
import com.utp.homesecure.home.infrastructure.AutomationRuleEntity;
import com.utp.homesecure.home.infrastructure.AutomationRuleRepository;
import com.utp.homesecure.monitoring.application.services.DeviceService;
import com.utp.homesecure.security.application.CurrentUser;
import com.utp.homesecure.shared.application.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/automations")
@Transactional
public class AutomationController {

    public record RuleRequest(String name, Long deviceId, RuleCondition condition, RuleAction action,
                              RuleSchedule schedule) {}
    public record EnabledRequest(boolean enabled) {}
    public record RuleView(Long id, String name, Long deviceId, String deviceName, RuleCondition condition,
                           RuleAction action, RuleSchedule schedule, boolean enabled) {}

    private final AutomationRuleRepository rules;
    private final DeviceService devices;
    private final CurrentUser current;

    public AutomationController(AutomationRuleRepository rules, DeviceService devices, CurrentUser current) {
        this.rules = rules;
        this.devices = devices;
        this.current = current;
    }

    @GetMapping
    public List<RuleView> list() {
        String home = current.requireController().getHomeAccountId();
        return rules.findByHomeAccountIdOrderById(home).stream().map(r -> view(home, r)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RuleView create(@RequestBody RuleRequest request) {
        String home = current.requireController().getHomeAccountId();
        AutomationRuleEntity rule = new AutomationRuleEntity();
        rule.setHomeAccountId(home);
        apply(home, rule, request);
        return view(home, rules.save(rule));
    }

    @PutMapping("/{id}")
    public RuleView update(@PathVariable Long id, @RequestBody RuleRequest request) {
        String home = current.requireController().getHomeAccountId();
        AutomationRuleEntity rule = find(home, id);
        apply(home, rule, request);
        return view(home, rule);
    }

    @PatchMapping("/{id}/enabled")
    public RuleView setEnabled(@PathVariable Long id, @RequestBody EnabledRequest request) {
        String home = current.requireController().getHomeAccountId();
        AutomationRuleEntity rule = find(home, id);
        rule.setEnabled(request.enabled());
        return view(home, rule);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        rules.delete(find(current.requireController().getHomeAccountId(), id));
    }

    private void apply(String home, AutomationRuleEntity rule, RuleRequest request) {
        if (request.condition() == null || request.action() == null)
            throw new IllegalArgumentException("Elige una condición y una acción");
        Long deviceId = null;
        String origin = "Sistema";
        if (!request.condition().isSystem()) {
            if (request.deviceId() == null) throw new IllegalArgumentException("Elige un dispositivo");
            var device = devices.find(home, request.deviceId());
            if (!devices.supports(device.getType(), request.condition()))
                throw new IllegalArgumentException("Ese dispositivo no puede detectar la condición elegida");
            deviceId = device.getId();
            origin = device.getName();
        }
        String name = request.name() == null || request.name().isBlank()
                ? origin + ": " + request.action().label() : request.name().trim();
        if (name.length() > 120) throw new IllegalArgumentException("El nombre de la regla es demasiado largo");
        rule.setName(name);
        rule.setDeviceId(deviceId);
        rule.setCondition(request.condition());
        rule.setAction(request.action());
        rule.setSchedule(request.schedule() == null ? RuleSchedule.ALWAYS : request.schedule());
    }

    private AutomationRuleEntity find(String home, Long id) {
        return rules.findById(id).filter(r -> r.getHomeAccountId().equals(home))
                .orElseThrow(() -> new NotFoundException("Automatización no encontrada"));
    }

    private RuleView view(String home, AutomationRuleEntity r) {
        String deviceName = r.getDeviceId() == null ? null : devices.find(home, r.getDeviceId()).getName();
        return new RuleView(r.getId(), r.getName(), r.getDeviceId(), deviceName, r.getCondition(), r.getAction(),
                r.getSchedule(), r.isEnabled());
    }
}
