package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Component
public class BranchRuleEvaluator implements RuleEvaluator {
    public String field() { return "BRANCH"; }
    public boolean test(StudentProfile s, EligibilityRule r) {
        String expected = r.getValue().trim();
        if (r.getOperator().equalsIgnoreCase("IN")) {
            return Arrays.stream(expected.split(",")).map(String::trim).anyMatch(v -> v.equalsIgnoreCase(s.getBranch()));
        }
        return s.getBranch().equalsIgnoreCase(expected);
    }
    public String actualValue(StudentProfile s) { return s.getBranch(); }
}
