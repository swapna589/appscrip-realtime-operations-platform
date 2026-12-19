package com.appscrip.operations.repository;

import com.appscrip.operations.entity.Rule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RuleRepository extends JpaRepository<Rule, Long> {

    List<Rule> findByEnabledTrue();

    List<Rule> findByRuleTypeAndEnabledTrue(String ruleType);
}