package com.example.placetrack.repository;
import com.example.placetrack.model.entity.UserAccount;
import com.example.placetrack.model.enums.UserType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    List<UserAccount> findByUserTypeOrderByFullName(UserType userType);
    boolean existsByEmailIgnoreCase(String email);
    @Override @EntityGraph(attributePaths = "company") List<UserAccount> findAll();
}
