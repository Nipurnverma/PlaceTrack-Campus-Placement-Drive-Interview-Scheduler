package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import org.springframework.stereotype.Component;

@Component
public class GraduationYearRuleEvaluator implements RuleEvaluator {
    public String field() { return "GRADUATION_YEAR"; }
    public boolean test(StudentProfile s, EligibilityRule r) {
        int a = s.getGraduationYear(); int b = Integer.parseInt(r.getValue());
        return switch (r.getOperator().toUpperCase()) {
            case "=", "==", "EQ" -> a == b;
            case ">=", "GTE" -> a >= b;
            case "<=", "LTE" -> a <= b;
            default -> throw new IllegalArgumentException("Unsupported graduation year operator: " + r.getOperator());
        };
    }
    public String actualValue(StudentProfile s) { return String.valueOf(s.getGraduationYear()); }
}
