package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;

public interface RuleEvaluator {
    String field();
    boolean test(StudentProfile student, EligibilityRule rule);
    String actualValue(StudentProfile student);
}
