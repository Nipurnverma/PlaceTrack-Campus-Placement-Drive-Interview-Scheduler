package com.example.placetrack.config;

import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.*;
import com.example.placetrack.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class DataSeeder implements CommandLineRunner {
    private final UserAccountRepository users;
    private final StudentProfileRepository profiles;
    private final CompanyRepository companies;
    private final DriveRepository drives;
    private final PlacementApplicationRepository applications;
    private final DriveRoundRepository rounds;
    private final RoundResultRepository results;
    private final PanelAvailabilityRepository availability;
    private final InterviewSlotRepository slots;

    public DataSeeder(UserAccountRepository users, StudentProfileRepository profiles, CompanyRepository companies,
                      DriveRepository drives, PlacementApplicationRepository applications, DriveRoundRepository rounds,
                      RoundResultRepository results, PanelAvailabilityRepository availability, InterviewSlotRepository slots) {
        this.users = users; this.profiles = profiles; this.companies = companies; this.drives = drives;
        this.applications = applications; this.rounds = rounds; this.results = results;
        this.availability = availability; this.slots = slots;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) return;
        List<Company> companyList = seedCompanies();
        UserAccount recruiterOne = saveUser("Rohit Sharma", "rohit@placetrack.local", UserType.RECRUITER, companyList.get(0));
        UserAccount recruiterTwo = saveUser("Priya Nair", "priya@placetrack.local", UserType.RECRUITER, companyList.get(1));
        UserAccount officer = saveUser("Dr. Mehta", "officer@placetrack.local", UserType.OFFICER, null);
        List<UserAccount> students = seedStudents();

        List<Drive> driveList = new ArrayList<>();
        driveList.add(seedDrive(companyList.get(0), recruiterOne, "Software Engineer", new BigDecimal("12.00"), "Pune", CompanyCategory.DREAM, DriveStatus.APPROVED));
        driveList.add(seedDrive(companyList.get(1), recruiterTwo, "Data Analyst", new BigDecimal("5.50"), "Indore", CompanyCategory.NORMAL, DriveStatus.APPROVED));
        driveList.add(seedDrive(companyList.get(2), recruiterOne, "Graduate Engineer Trainee", new BigDecimal("7.00"), "Bengaluru", CompanyCategory.SUPER, DriveStatus.DRAFT));
        driveList.add(seedDrive(companyList.get(3), recruiterTwo, "QA Engineer", new BigDecimal("3.50"), "Remote", CompanyCategory.NORMAL, DriveStatus.DRAFT));
        driveList.add(seedDrive(companyList.get(4), recruiterOne, "Product Engineer", new BigDecimal("14.00"), "Hyderabad", CompanyCategory.DREAM, DriveStatus.DRAFT));
        driveList.add(seedDrive(companyList.get(5), recruiterTwo, "Support Engineer", new BigDecimal("4.50"), "Indore", CompanyCategory.NORMAL, DriveStatus.DRAFT));
        seedApplications(driveList.get(0), students);
        seedAvailability(driveList.get(0), recruiterOne, recruiterTwo, officer);
    }

    private List<Company> seedCompanies() {
        String[][] data = {
                {"TechNova", "Software & IT", "DREAM"}, {"DataCore", "Analytics", "NORMAL"},
                {"CloudEdge", "Cloud Services", "SUPER"}, {"BuildSoft", "Product Engineering", "NORMAL"},
                {"FinEdge", "FinTech", "DREAM"}, {"InnovateX", "Technology", "NORMAL"}
        };
        List<Company> out = new ArrayList<>();
        for (String[] row : data) {
            Company c = new Company(); c.setName(row[0]); c.setSector(row[1]); c.setCategory(CompanyCategory.valueOf(row[2]));
            c.setWebsite("https://example.com"); c.setDescription(row[0] + " sample company for PlaceTrack demonstration.");
            out.add(companies.save(c));
        }
        return out;
    }

    private UserAccount saveUser(String name, String email, UserType type, Company company) {
        UserAccount u = new UserAccount(); u.setFullName(name); u.setEmail(email); u.setUserType(type); u.setCompany(company);
        return users.save(u);
    }

    private List<UserAccount> seedStudents() {
        String[] first = {"Ananya", "Vivek", "Isha", "Rahul", "Meera", "Karan", "Neha", "Arjun", "Riya", "Aman",
                "Sana", "Dev", "Priya", "Kabir", "Aarav", "Diya", "Ishaan", "Maya", "Aditya", "Tara"};
        String[] last = {"Sharma", "Patel", "Verma", "Gupta", "Nair", "Singh", "Joshi", "Rao", "Khan", "Mehta"};
        String[] branches = {"CSE", "IT", "ECE", "MECH"};
        List<UserAccount> out = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            String name = first[i % first.length] + " " + last[(i * 3) % last.length];
            UserAccount u = saveUser(name, "student" + String.format("%02d", i + 1) + "@placetrack.local", UserType.STUDENT, null);
            StudentProfile p = new StudentProfile(); p.setUser(u); 
            p.setRollNo("PT2026" + String.format("%03d", i + 1)); p.setBranch(branches[i % branches.length]);
            p.setCgpa(Math.round((6.2 + ((i * 7) % 39) / 10.0) * 100.0) / 100.0);
            p.setGraduationYear(2026); p.setActiveBacklogs((i % 7 == 0) ? 1 : 0);
            Set<String> skills = new LinkedHashSet<>();
            if (i % 2 == 0) skills.add("Java"); if (i % 3 == 0) skills.add("SQL");
            if (i % 4 == 0) skills.add("React"); if (i % 5 == 0) skills.add("Python");
            p.setSkills(skills);
            if (i == 19) { p.setPlacedStatus(PlacedStatus.PLACED); p.setHighestPackage(new BigDecimal("6.00")); }
            profiles.save(p); out.add(u);
        }
        return out;
    }

    private Drive seedDrive(Company company, UserAccount creator, String title, BigDecimal packageLpa,
                            String location, CompanyCategory category, DriveStatus status) {
        Drive d = new Drive(); d.setCompany(company); d.setTitle(title); d.setPackageLpa(packageLpa); d.setLocation(location);
        d.setDeadline(LocalDate.now().plusDays(30)); d.setStatus(status); d.setCreatedBy(creator);
        DriveRound r1 = new DriveRound(); r1.setDrive(d); r1.setRoundNo(1); r1.setName("Aptitude"); r1.setType(RoundType.APTITUDE); r1.setDurationMin(20);
        DriveRound r2 = new DriveRound(); r2.setDrive(d); r2.setRoundNo(2); r2.setName("Technical"); r2.setType(RoundType.TECH); r2.setDurationMin(20);
        DriveRound r3 = new DriveRound(); r3.setDrive(d); r3.setRoundNo(3); r3.setName("HR"); r3.setType(RoundType.HR); r3.setDurationMin(20);
        d.getRounds().addAll(List.of(r1, r2, r3));
        addRule(d, "CGPA", ">=", "7.0", true);
        addRule(d, "BRANCH", "IN", "CSE,IT,ECE", true);
        addRule(d, "ACTIVE_BACKLOGS", "<=", "0", true);
        addRule(d, "GRADUATION_YEAR", "=", "2026", false);
        Drive saved = drives.save(d);
        return saved;
    }

    private void addRule(Drive d, String field, String operator, String value, boolean required) {
        EligibilityRule r = new EligibilityRule(); r.setDrive(d); r.setField(field); r.setOperator(operator); r.setValue(value); r.setRequired(required);
        d.getRules().add(r);
    }

    private void seedApplications(Drive drive, List<UserAccount> students) {
        List<UserAccount> eligible = students.stream().filter(u -> {
            StudentProfile p = profiles.findById(u.getId()).orElseThrow();
            return p.getCgpa() >= 7.0 && Set.of("CSE", "IT", "ECE").contains(p.getBranch()) && p.getActiveBacklogs() == 0;
        }).limit(8).toList();
        List<DriveRound> driveRounds = rounds.findByDriveIdOrderByRoundNo(drive.getId());
        for (int i = 0; i < eligible.size(); i++) {
            PlacementApplication a = new PlacementApplication(); a.setDrive(drive); a.setStudent(eligible.get(i));
            if (i < 3) a.setStage(ApplicationStage.APPLIED);
            else if (i < 5) { a.setStage(ApplicationStage.IN_ROUND); a.setCurrentRound(driveRounds.get(1)); }
            else if (i == 5) { a.setStage(ApplicationStage.SHORTLISTED); a.setCurrentRound(driveRounds.get(1)); }
            else if (i == 6) { a.setStage(ApplicationStage.SELECTED); a.setCurrentRound(driveRounds.get(2)); a.setOfferedPackage(new BigDecimal("12.00")); }
            else { a.setStage(ApplicationStage.REJECTED); a.setCurrentRound(driveRounds.get(0)); }
            a.setEligibilitySnapshot("{\"eligibleAtApplication\":true,\"seeded\":true}");
            PlacementApplication saved = applications.save(a);
            if (i == 4 || i == 5) {
                RoundResult result = new RoundResult(); result.setApplication(saved); result.setRound(driveRounds.get(0));
                result.setScore(new BigDecimal(i == 4 ? "82.00" : "78.00")); result.setDecision("SHORTLISTED"); result.setPublished(true);
                results.save(result);
            }
            if (i == 6) {
                StudentProfile p = profiles.findById(eligible.get(i).getId()).orElseThrow();
                p.setPlacedStatus(PlacedStatus.DREAM); p.setHighestPackage(new BigDecimal("12.00")); profiles.save(p);
            }
        }
    }

    private void seedAvailability(Drive drive, UserAccount recruiterOne, UserAccount recruiterTwo, UserAccount officer) {
        DriveRound round = rounds.findByDriveIdOrderByRoundNo(drive.getId()).get(1);
        LocalDate date = LocalDate.now().plusDays(2);
        for (UserAccount panelist : List.of(recruiterOne, recruiterTwo, officer)) {
            PanelAvailability a = new PanelAvailability(); a.setRound(round); a.setPanelist(panelist);
            a.setAvailableFrom(LocalDateTime.of(date, java.time.LocalTime.of(10, 0)));
            a.setAvailableTo(LocalDateTime.of(date, java.time.LocalTime.of(13, 0)));
            availability.save(a);
        }
        List<PlacementApplication> applicants = applications.findByDriveIdOrderByAppliedAtAsc(drive.getId()).stream()
                .filter(a -> a.getStage() == ApplicationStage.IN_ROUND && a.getCurrentRound().getRoundNo() == 2).toList();
        if (!applicants.isEmpty()) {
            // A sample future interview gives the student dashboard a meaningful next-interview card.
            InterviewSlot slot = new InterviewSlot(); slot.setApplication(applicants.get(0)); slot.setRound(round);
            slot.setPanelist(recruiterOne); slot.setStartAt(LocalDateTime.of(date, java.time.LocalTime.of(10, 0)));
            slot.setEndAt(LocalDateTime.of(date, java.time.LocalTime.of(10, 20))); slot.setRoom("Room 204");
            slots.save(slot);
        }
    }
}
