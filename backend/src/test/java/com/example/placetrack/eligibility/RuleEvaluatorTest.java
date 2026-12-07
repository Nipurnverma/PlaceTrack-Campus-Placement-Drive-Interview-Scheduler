package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleEvaluatorTest {
    @Test
    void cgpaGteRulePassesForStudentAboveThreshold() {
        StudentProfile student = new StudentProfile(); student.setCgpa(8.2);
        EligibilityRule rule = rule("CGPA", ">=", "7.0");
        assertTrue(new CgpaRuleEvaluator().test(student, rule));
    }
    @Test
    void cgpaGteRuleFailsForStudentBelowThreshold() {
        StudentProfile student = new StudentProfile(); student.setCgpa(6.5);
        EligibilityRule rule = rule("CGPA", ">=", "7.0");
        assertFalse(new CgpaRuleEvaluator().test(student, rule));
    }
    @Test
    void branchInRuleMatchesCommaSeparatedBranches() {
        StudentProfile student = new StudentProfile(); student.setBranch("IT");
        EligibilityRule rule = rule("BRANCH", "IN", "CSE, IT, ECE");
        assertTrue(new BranchRuleEvaluator().test(student, rule));
    }
    @Test
    void backlogRuleAllowsZeroWhenMaximumIsZero() {
        StudentProfile student = new StudentProfile(); student.setActiveBacklogs(0);
        EligibilityRule rule = rule("ACTIVE_BACKLOGS", "<=", "0");
        assertTrue(new BacklogRuleEvaluator().test(student, rule));
    }
    private EligibilityRule rule(String field, String operator, String value) {
        EligibilityRule rule = new EligibilityRule(); rule.setField(field); rule.setOperator(operator); rule.setValue(value); rule.setRequired(true); return rule;
    }
}
