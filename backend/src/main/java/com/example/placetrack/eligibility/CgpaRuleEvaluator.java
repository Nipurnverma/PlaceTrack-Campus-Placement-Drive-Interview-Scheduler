package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import org.springframework.stereotype.Component;

@Component
public class CgpaRuleEvaluator implements RuleEvaluator {
    public String field() { return "CGPA"; }
    public boolean test(StudentProfile s, EligibilityRule r) {
        double actual = s.getCgpa(); double expected = Double.parseDouble(r.getValue());
        return switch (r.getOperator().toUpperCase()) {
            case ">=", "GTE" -> actual >= expected;
            case ">", "GT" -> actual > expected;
            case "<=", "LTE" -> actual <= expected;
            case "<", "LT" -> actual < expected;
            case "=", "==", "EQ" -> Double.compare(actual, expected) == 0;
            default -> throw new IllegalArgumentException("Unsupported CGPA operator: " + r.getOperator());
        };
    }
    public String actualValue(StudentProfile s) { return String.valueOf(s.getCgpa()); }
}
