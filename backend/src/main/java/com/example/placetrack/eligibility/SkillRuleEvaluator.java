package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import org.springframework.stereotype.Component;

@Component
public class SkillRuleEvaluator implements RuleEvaluator {
    public String field() { return "SKILL"; }
    public boolean test(StudentProfile s, EligibilityRule r) {
        return s.getSkills().stream().anyMatch(skill -> skill.equalsIgnoreCase(r.getValue().trim()));
    }
    public String actualValue(StudentProfile s) { return String.join(", ", s.getSkills()); }
}
