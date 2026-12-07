package com.example.placetrack.service;

import com.example.placetrack.model.entity.Drive;
import com.example.placetrack.model.entity.StudentProfile;
import com.example.placetrack.model.enums.PlacedStatus;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class OfferPolicyService {
    public List<String> failures(StudentProfile student, Drive drive) {
        if (student.getPlacedStatus() == PlacedStatus.UNPLACED) return List.of();
        if (drive.getCompany().getCategory().name().equals("DREAM")) return List.of();
        BigDecimal current = student.getHighestPackage() == null ? BigDecimal.ZERO : student.getHighestPackage();
        BigDecimal minimum = current.multiply(new BigDecimal("1.5"));
        if (drive.getPackageLpa().compareTo(minimum) >= 0) return List.of();
        List<String> reasons = new ArrayList<>();
        reasons.add("offer policy: package " + drive.getPackageLpa() + " LPA < 1.5 x current " + current + " LPA");
        return reasons;
    }
}
