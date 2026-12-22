
package com.appscrip.operations.controller;

import com.appscrip.operations.dto.RuleRequest;
import com.appscrip.operations.entity.Rule;
import com.appscrip.operations.service.RuleService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rules")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:5173}")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Rule createRule(@Valid @RequestBody RuleRequest request) {
        return ruleService.createRule(request);
    }

    @GetMapping
    public List<Rule> getAllRules() {
        return ruleService.getAllRules();
    }

    @PatchMapping("/{id}/enabled")
    public Rule updateRuleStatus(
            @PathVariable Long id,
            @RequestParam boolean enabled) {

        return ruleService.updateRuleStatus(id, enabled);
    }
}
