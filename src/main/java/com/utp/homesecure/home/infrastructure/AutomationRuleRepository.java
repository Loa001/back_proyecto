package com.utp.homesecure.home.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AutomationRuleRepository extends JpaRepository<AutomationRuleEntity, Long> {
    List<AutomationRuleEntity> findByHomeAccountIdOrderById(String homeAccountId);
    void deleteByDeviceId(Long deviceId);
}
