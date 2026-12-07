package com.example.placetrack.eligibility;

import com.example.placetrack.model.entity.Company;
import com.example.placetrack.model.entity.Drive;
import com.example.placetrack.model.entity.StudentProfile;
import com.example.placetrack.model.enums.CompanyCategory;
import com.example.placetrack.model.enums.PlacedStatus;
import com.example.placetrack.service.OfferPolicyService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class OfferPolicyServiceTest {
    private final OfferPolicyService policy = new OfferPolicyService();
    @Test void unplacedStudentHasNoOfferRestriction() {
        StudentProfile p = new StudentProfile(); p.setPlacedStatus(PlacedStatus.UNPLACED);
        Drive d = drive(CompanyCategory.NORMAL, "4.0");
        assertTrue(policy.failures(p, d).isEmpty());
    }
    @Test void placedStudentCanApplyToDreamDrive() {
        StudentProfile p = placed();
        assertTrue(policy.failures(p, drive(CompanyCategory.DREAM, "7.0")).isEmpty());
    }
    @Test void placedStudentNeedsAtLeastOnePointFiveTimesCurrentOfferForNormalDrive() {
        StudentProfile p = placed();
        assertFalse(policy.failures(p, drive(CompanyCategory.NORMAL, "8.9")).isEmpty());
        assertTrue(policy.failures(p, drive(CompanyCategory.NORMAL, "9.0")).isEmpty());
    }
    private StudentProfile placed() { StudentProfile p = new StudentProfile(); p.setPlacedStatus(PlacedStatus.PLACED); p.setHighestPackage(new BigDecimal("6.0")); return p; }
    private Drive drive(CompanyCategory category, String packageLpa) {
        Company c = new Company(); c.setCategory(category);
        Drive d = new Drive(); d.setCompany(c); d.setPackageLpa(new BigDecimal(packageLpa)); return d;
    }
}
