package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import org.springframework.stereotype.Component;

@Component
public class BacklogRuleEvaluator implements RuleEvaluator {
    public String field() { return "ACTIVE_BACKLOGS"; }
    public boolean test(StudentProfile s, EligibilityRule r) {
        int a = s.getActiveBacklogs(); int b = Integer.parseInt(r.getValue());
        return switch (r.getOperator().toUpperCase()) {
            case "<=", "LTE" -> a <= b;
            case ">=", "GTE" -> a >= b;
            case "=", "==", "EQ" -> a == b;
            case "<", "LT" -> a < b;
            case ">", "GT" -> a > b;
            default -> throw new IllegalArgumentException("Unsupported backlog operator: " + r.getOperator());
        };
    }
    public String actualValue(StudentProfile s) { return String.valueOf(s.getActiveBacklogs()); }
}
