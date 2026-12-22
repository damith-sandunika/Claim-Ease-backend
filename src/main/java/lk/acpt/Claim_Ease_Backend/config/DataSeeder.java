package lk.acpt.Claim_Ease_Backend.config;

import lk.acpt.Claim_Ease_Backend.entity.ApprovalRule;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.repository.ApprovalRuleRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ApprovalRuleRepository approvalRuleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.email:admin@claimease.lk}")
    private String adminEmail;

    @Value("${app.seed.admin.password:Admin@123}")
    private String adminPassword;

    @Value("${app.seed.admin.name:System Administrator}")
    private String adminName;

    @Value("${app.seed.admin.phone:+94770000000}")
    private String adminPhone;

    @Override
    public void run(String... args) {
        seedAdminUser();
        seedDefaultApprovalRules();
    }

    private void seedAdminUser() {
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            User admin = User.builder()
                    .fullName(adminName)
                    .email(adminEmail)
                    .passwordHash(passwordEncoder.encode(adminPassword))
                    .phone(adminPhone)
                    .role(Role.ADMIN)
                    .isActive(true)
                    .build();
            userRepository.save(admin);
            log.info("Seeded default Admin account: {}", adminEmail);
        }
    }

    private void seedDefaultApprovalRules() {
        if (approvalRuleRepository.count() == 0) {
            List<ApprovalRule> defaults = List.of(
                    ApprovalRule.builder()
                            .ruleName("Tier 1 - Standard Claims (Up to Rs. 100,000)")
                            .minAmount(BigDecimal.ZERO)
                            .maxAmount(new BigDecimal("100000.00"))
                            .requiredRole(Role.CLAIMS_OFFICER)
                            .levelOrder(1)
                            .isActive(true)
                            .build(),
                    ApprovalRule.builder()
                            .ruleName("Tier 2 - High Value Claims (Rs. 100,001 - Rs. 500,000)")
                            .minAmount(new BigDecimal("100000.01"))
                            .maxAmount(new BigDecimal("500000.00"))
                            .requiredRole(Role.CLAIMS_MANAGER)
                            .levelOrder(2)
                            .isActive(true)
                            .build(),
                    ApprovalRule.builder()
                            .ruleName("Tier 3 - Executive Escalation (Above Rs. 500,000)")
                            .minAmount(new BigDecimal("500000.01"))
                            .maxAmount(null)
                            .requiredRole(Role.ADMIN)
                            .levelOrder(3)
                            .isActive(true)
                            .build()
            );
            approvalRuleRepository.saveAll(defaults);
            log.info("Seeded {} default approval rules", defaults.size());
        }
    }
}
