package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.exception.ResourceNotFoundException;
import com.example.placetrack.model.entity.StudentProfile;
import com.example.placetrack.model.entity.UserAccount;
import com.example.placetrack.model.enums.UserType;
import com.example.placetrack.repository.StudentProfileRepository;
import com.example.placetrack.repository.UserAccountRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class StudentService {
    private final StudentProfileRepository profiles;
    private final UserAccountRepository users;
    private final UserLookupService lookup;
    private final ViewMapper views;
    public StudentService(StudentProfileRepository profiles, UserAccountRepository users, UserLookupService lookup, ViewMapper views) {
        this.profiles = profiles; this.users = users; this.lookup = lookup; this.views = views;
    }
    @Transactional(readOnly = true)
    public StudentProfileView get(Long id) { return views.profile(lookup.profile(id)); }
    @Transactional
    public StudentProfileView update(Long id, StudentProfileRequest request, Long actorId) {
        UserAccount actor = lookup.user(actorId);
        if (actor.getUserType() != UserType.OFFICER && !actor.getId().equals(id))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Students can update their own profile; placement officers can update any profile.");
        StudentProfile p = lookup.profile(id);
        p.setRollNo(request.rollNo().trim()); p.setBranch(request.branch().trim()); p.setCgpa(request.cgpa());
        p.setGraduationYear(request.graduationYear()); p.setActiveBacklogs(request.activeBacklogs());
        p.setSkills(request.skills() == null ? new HashSet<>() : new HashSet<>(request.skills()));
        return views.profile(profiles.save(p));
    }
    @Transactional
    public StudentImportResult importCsv(MultipartFile file, Long actorId) {
        lookup.requireType(actorId, UserType.OFFICER);
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Choose a CSV file.");
        int imported = 0; List<String> errors = new ArrayList<>();
        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).build().parse(reader)) {
            Set<String> headers = parser.getHeaderMap().keySet().stream().map(h -> h.trim().toLowerCase()).collect(java.util.stream.Collectors.toSet());
            for (String required : List.of("rollno", "fullname", "email", "branch", "cgpa", "activebacklogs", "graduationyear")) {
                if (!headers.contains(required)) throw new IllegalArgumentException("Missing CSV header: " + required);
            }
            for (CSVRecord row : parser) {
                try {
                    String fullName = csvValue(row, "fullname").trim();
                    String email = csvValue(row, "email").trim();
                    String roll = csvValue(row, "rollno").trim();
                    String branch = csvValue(row, "branch").trim();
                    if (fullName.isBlank() || email.isBlank() || roll.isBlank() || branch.isBlank())
                        throw new IllegalArgumentException("Full name, email, roll number and branch are required.");
                    double cgpa = Double.parseDouble(csvValue(row, "cgpa").trim());
                    int backlogs = Integer.parseInt(csvValue(row, "activebacklogs").trim());
                    int graduationYear = Integer.parseInt(csvValue(row, "graduationyear").trim());
                    if (cgpa < 0 || cgpa > 10) throw new IllegalArgumentException("CGPA must be between 0 and 10.");
                    if (backlogs < 0) throw new IllegalArgumentException("Active backlogs cannot be negative.");
                    if (graduationYear < 2020 || graduationYear > 2100) throw new IllegalArgumentException("Graduation year must be between 2020 and 2100.");
                    if (users.existsByEmailIgnoreCase(email) || profiles.findByRollNoIgnoreCase(roll).isPresent())
                        throw new IllegalArgumentException("Email or roll number already exists.");
                    String skillText = headers.contains("skills") ? csvValue(row, "skills") : "";
                    Set<String> skills = skillText == null || skillText.isBlank() ? new HashSet<>() :
                            new HashSet<>(Arrays.stream(skillText.split("[,;]")).map(String::trim).filter(s -> !s.isBlank()).toList());
                    UserAccount u = new UserAccount(); u.setFullName(fullName); u.setEmail(email); u.setUserType(UserType.STUDENT);
                    u = users.save(u);
                    StudentProfile p = new StudentProfile(); p.setUser(u);  p.setRollNo(roll);
                    p.setBranch(branch); p.setCgpa(cgpa); p.setActiveBacklogs(backlogs);
                    p.setGraduationYear(graduationYear); p.setSkills(skills);
                    profiles.save(p); imported++;
                } catch (Exception ex) { errors.add("Row " + (row.getRecordNumber() + 1) + ": " + ex.getMessage()); }
            }
        } catch (IllegalArgumentException ex) { throw ex; }
        catch (Exception ex) { throw new IllegalArgumentException("Could not parse student CSV: " + ex.getMessage()); }
        return new StudentImportResult(imported, errors);
    }
    private String csvValue(CSVRecord record, String column) {
        return record.toMap().entrySet().stream().filter(e -> e.getKey().trim().equalsIgnoreCase(column))
                .map(Map.Entry::getValue).findFirst().orElse("");
    }
}
