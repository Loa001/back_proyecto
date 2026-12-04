package com.utp.homesecure.home.infrastructure;

import com.utp.homesecure.home.domain.RuleAction;
import com.utp.homesecure.home.domain.RuleCondition;
import com.utp.homesecure.home.domain.RuleSchedule;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "automation_rules")
public class AutomationRuleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "home_account_id", nullable = false, length = 36)
    private String homeAccountId;

    @Column(nullable = false, length = 120)
    private String name;

    /** Nulo en las reglas sobre el propio sistema (activado o desactivado). */
    @Column(name = "device_id")
    private Long deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_condition", nullable = false, length = 30)
    private RuleCondition condition;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_action", nullable = false, length = 30)
    private RuleAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_schedule", nullable = false, length = 20)
    private RuleSchedule schedule;

    @Column(nullable = false)
    private boolean enabled = true;
}
