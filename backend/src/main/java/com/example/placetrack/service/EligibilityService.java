package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.eligibility.RuleEvaluator;
import com.example.placetrack.model.entity.Drive;
import com.example.placetrack.model.entity.EligibilityRule;
import com.example.placetrack.model.entity.StudentProfile;
import com.example.placetrack.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EligibilityService {
    private final Map<String, RuleEvaluator> evaluators;
    private final StudentProfileRepository profiles;
    public EligibilityService(List<RuleEvaluator> evaluators, StudentProfileRepository profiles) {
        this.evaluators = evaluators.stream().collect(Collectors.toMap(e -> e.field().toUpperCase(), e -> e));
        this.profiles = profiles;
    }
    public List<String> evaluate(StudentProfile student, List<EligibilityRule> rules) {
        List<String> failures = new ArrayList<>();
        for (EligibilityRule rule : rules) {
            if (!rule.isRequired()) continue;
            RuleEvaluator evaluator = evaluators.get(rule.getField().trim().toUpperCase());
            if (evaluator == null) throw new IllegalArgumentException("Unsupported eligibility field: " + rule.getField());
            if (!evaluator.test(student, rule)) {
                failures.add(rule.getField().toLowerCase() + " " + rule.getOperator() + " " + rule.getValue()
                        + " failed (student has " + evaluator.actualValue(student) + ")");
            }
        }
        return failures;
    }
    public EligibilityResponse preview(Drive drive) {
        List<StudentProfile> all = profiles.findAll();
        List<EligibilityCandidate> candidates = new ArrayList<>();
        Map<String, Long> exclusions = new LinkedHashMap<>();
        long eligible = 0;
        for (StudentProfile profile : all) {
            List<String> reasons = evaluate(profile, drive.getRules());
            boolean ok = reasons.isEmpty();
            if (ok) eligible++;
            else reasons.forEach(reason -> {
                String category = reason.substring(0, Math.max(0, reason.indexOf(' ')));
                exclusions.merge(category, 1L, Long::sum);
            });
            candidates.add(new EligibilityCandidate(profile.getUserId(), profile.getUser().getFullName(),
                    profile.getRollNo(), profile.getBranch(), profile.getCgpa(), ok, false, reasons));
        }
        return new EligibilityResponse(drive.getId(), all.size(), eligible, candidates, exclusions);
    }
    public List<String> validateDriveRules(List<EligibilityRule> rules) {
        for (EligibilityRule r : rules) {
            String field = r.getField().trim().toUpperCase();
            if (!evaluators.containsKey(field)) throw new IllegalArgumentException("Unsupported rule field: " + r.getField());
            if (r.getValue() == null || r.getValue().isBlank()) throw new IllegalArgumentException("Rule value is required for " + field);
            // Validate numeric rule values before persisting a drive.
            String operator = r.getOperator().trim().toUpperCase();
            if (field.equals("BRANCH")) {
                if (!Set.of("IN", "=", "==", "EQ").contains(operator))
                    throw new IllegalArgumentException("Branch rules support IN or =.");
                if (operator.equals("IN") && Arrays.stream(r.getValue().split(",")).allMatch(String::isBlank))
                    throw new IllegalArgumentException("Provide at least one branch for an IN rule.");
            } else if (field.equals("SKILL")) {
                if (!Set.of("CONTAINS", "=", "==", "EQ").contains(operator))
                    throw new IllegalArgumentException("Skill rules support CONTAINS or =.");
            } else if (Set.of("CGPA", "ACTIVE_BACKLOGS", "GRADUATION_YEAR").contains(field)) {
                try { Double.parseDouble(r.getValue()); }
                catch (NumberFormatException ex) { throw new IllegalArgumentException("Rule value must be numeric for " + field); }
                Set<String> numericOperators = field.equals("GRADUATION_YEAR")
                        ? Set.of("=", "==", "EQ", ">=", "GTE", "<=", "LTE")
                        : Set.of(">=", "GTE", ">", "GT", "<=", "LTE", "<", "LT", "=", "==", "EQ");
                if (!numericOperators.contains(operator)) throw new IllegalArgumentException("Unsupported operator " + operator + " for " + field);
            }
        }
        return List.of();
    }
}
