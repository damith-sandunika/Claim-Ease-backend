package lk.acpt.Claim_Ease_Backend.config;

import lk.acpt.Claim_Ease_Backend.entity.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.*;
import lk.acpt.Claim_Ease_Backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AssessorRepository assessorRepository;
    private final GarageRepository garageRepository;
    private final PolicyRepository policyRepository;
    private final ClaimRepository claimRepository;
    private final AssessorReportRepository assessorReportRepository;
    private final GarageEstimateRepository estimateRepository;
    private final FinalBillRepository finalBillRepository;
    private final ApprovalRuleRepository approvalRuleRepository;
    private final ClaimApprovalRepository claimApprovalRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final VehicleTypeConfigRepository vehicleTypeRepo;
    private final CoverTypeConfigRepository coverTypeRepo;
    private final SystemSettingRepository systemSettingRepository;
    private final DocumentLayoutRepository documentLayoutRepository;
    private final AuditLogRepository auditLogRepository;
    private final RepairCostBenchmarkRepository repairCostBenchmarkRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.email:admin@claimease.lk}")
    private String adminEmail;

    @Value("${app.seed.admin.password:Admin@123}")
    private String adminPassword;

    @Value("${app.seed.admin.name:System Administrator}")
    private String adminName;

    @Value("${app.seed.admin.phone:+94770000000}")
    private String adminPhone;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.demo-data:false}")
    private boolean seedDemoDataEnabled;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            log.info("DataSeeder disabled (app.seed.enabled=false)");
            return;
        }
        User admin = seedAdminUser();
        seedDemoRoleAccounts();
        List<ApprovalRule> rules = seedDefaultApprovalRules();
        seedDefaultMasterTypes();
        seedDefaultSystemSettings();
        seedDefaultDocumentLayouts();
        seedDefaultNotificationTemplates();
        seedSriLankaRepairBenchmarks();
        if (seedDemoDataEnabled) {
            seedDemoData(admin, rules);
            normalizeLegacyReferenceNumbers();
            seedMissingClaimAuditHistory();
            seedSampleNotificationLogs();
        } else {
            log.info("Clean production seed active — demo data skipped (Admin & system defaults only)");
        }
    }

    private void normalizeLegacyReferenceNumbers() {
        // Normalize legacy POL-2026-100001 -> POL-1, POL-2, ...
        List<Policy> allPolicies = policyRepository.findAll();
        allPolicies.sort(java.util.Comparator.comparing(Policy::getId));
        int polCounter = 0;
        for (Policy p : allPolicies) {
            polCounter++;
            if (p.getPolicyNumber() != null && p.getPolicyNumber().matches("POL-\\d{4}-\\d+")) {
                String clean = "POL-" + polCounter;
                if (!policyRepository.existsByPolicyNumberIgnoreCase(clean)) {
                    p.setPolicyNumber(clean);
                    policyRepository.save(p);
                }
            }
        }

        // Normalize legacy CLM-2026-10001 -> CLM-1, CLM-2, ...
        List<Claim> allClaims = claimRepository.findAll();
        allClaims.sort(java.util.Comparator.comparing(Claim::getId));
        int clmCounter = 0;
        for (Claim c : allClaims) {
            clmCounter++;
            if (c.getClaimNumber() != null && c.getClaimNumber().matches("CLM-\\d{4}-\\d+")) {
                String clean = "CLM-" + clmCounter;
                if (allClaims.stream().noneMatch(other -> clean.equalsIgnoreCase(other.getClaimNumber()))) {
                    c.setClaimNumber(clean);
                    claimRepository.save(c);
                }
            }
        }

        // Assign sequential EMP-1, EMP-2, ... to staff members missing employeeCode
        List<User> allUsers = userRepository.findAll();
        allUsers.sort(java.util.Comparator.comparing(User::getId));
        for (User u : allUsers) {
            if (u.getRole() != Role.POLICYHOLDER && u.getRole() != Role.GARAGE
                    && (u.getEmployeeCode() == null || u.getEmployeeCode().isBlank())) {
                String code = lk.acpt.Claim_Ease_Backend.util.ClaimNumberGenerator.nextCode(
                        "EMP-",
                        allUsers.stream().map(User::getEmployeeCode).toList()
                );
                u.setEmployeeCode(code);
                if (u.getBranch() == null) u.setBranch("Colombo Head Office");
                if (u.getDepartment() == null) {
                    u.setDepartment(switch (u.getRole()) {
                        case ADMIN -> "Administration";
                        case CLAIMS_MANAGER -> "Claims Management";
                        case CLAIMS_OFFICER -> "Claims Operations";
                        case ASSESSOR -> "Field Assessment";
                        default -> "Operations";
                    });
                }
                if (u.getDesignation() == null) {
                    u.setDesignation(u.getRole().name().replace('_', ' '));
                }
                userRepository.save(u);
            }
        }
    }

    private void seedMissingClaimAuditHistory() {
        claimRepository.findAll().stream()
                .filter(c -> "CLM-1".equals(c.getClaimNumber()) || "CLM-2026-10001".equals(c.getClaimNumber()))
                .findFirst()
                .ifPresent(c1 -> {
            List<AuditLog> existing = auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc("CLAIM", c1.getId());
            if (existing.size() <= 1) {
                User customer = c1.getPolicyholder();
                User assessorUser = c1.getAssignedAssessor() != null ? c1.getAssignedAssessor().getUser() : null;
                User officer = c1.getAssignedOfficer();
                User manager = userRepository.findByEmailIgnoreCase("manager@claimease.lk").orElse(officer);

                auditLogRepository.saveAll(List.of(
                        AuditLog.builder()
                                .entityType("CLAIM").entityId(c1.getId()).action("CLAIM_CREATED")
                                .performedBy(customer).performedByName(customer.getFullName()).performedRole(Role.POLICYHOLDER.name())
                                .oldValue(null).newValue("REPORTED")
                                .reason("Accident reported at " + c1.getLocationAddress()).build(),
                        AuditLog.builder()
                                .entityType("CLAIM").entityId(c1.getId()).action("ASSESSOR_ASSIGNED")
                                .performedBy(officer).performedByName(officer != null ? officer.getFullName() : "System").performedRole(Role.CLAIMS_OFFICER.name())
                                .oldValue("REPORTED").newValue("ASSESSOR_ASSIGNED")
                                .reason("Dispatched nearest assessor: " + (assessorUser != null ? assessorUser.getFullName() : "Assigned")).build(),
                        AuditLog.builder()
                                .entityType("CLAIM").entityId(c1.getId()).action("ASSESSMENT_SUBMITTED")
                                .performedBy(assessorUser).performedByName(assessorUser != null ? assessorUser.getFullName() : "Assessor").performedRole(Role.ASSESSOR.name())
                                .oldValue("ASSESSOR_ASSIGNED").newValue("ASSESSMENT_SUBMITTED")
                                .reason("Site inspection completed — Moderate damage, Est: Rs. 190,000.00").build(),
                        AuditLog.builder()
                                .entityType("CLAIM").entityId(c1.getId()).action("ESTIMATE_SELECTED")
                                .performedBy(officer).performedByName(officer != null ? officer.getFullName() : "Officer").performedRole(Role.CLAIMS_OFFICER.name())
                                .oldValue("ESTIMATES_SUBMITTED").newValue("PENDING_APPROVAL | Rs. 185,000.00")
                                .reason("Selected lowest fair garage estimate").build(),
                        AuditLog.builder()
                                .entityType("CLAIM").entityId(c1.getId()).action("CLAIM_APPROVED")
                                .performedBy(manager).performedByName(manager != null ? manager.getFullName() : "Manager").performedRole(Role.CLAIMS_MANAGER.name())
                                .oldValue("PENDING_APPROVAL").newValue("APPROVED | Rs. 185,000.00")
                                .reason("Approved payout within policy coverage limit").build()
                ));
                log.info("Enriched full lifecycle audit history for demo claim CLM-2026-10001");
            }
        });
    }

    private void seedDefaultDocumentLayouts() {
        int seeded = 0;
        for (DocumentLayout def : lk.acpt.Claim_Ease_Backend.util.DocumentLayoutDefaults.getAllDefaults()) {
            if (documentLayoutRepository.findByLayoutCode(def.getLayoutCode()).isEmpty()) {
                documentLayoutRepository.save(def);
                seeded++;
            }
        }
        if (seeded > 0) {
            log.info("Seeded {} default printable document layouts", seeded);
        }
    }

    private void seedDefaultMasterTypes() {
        if (vehicleTypeRepo.count() == 0) {
            vehicleTypeRepo.saveAll(List.of(
                    VehicleTypeConfig.builder().code("CAR").name("Car").description("Private passenger sedan / hatchback").isActive(true).build(),
                    VehicleTypeConfig.builder().code("SUV").name("SUV / Jeep").description("Sport utility & 4x4 vehicles").isActive(true).build(),
                    VehicleTypeConfig.builder().code("VAN").name("Van").description("Passenger or dual-purpose van").isActive(true).build(),
                    VehicleTypeConfig.builder().code("MOTORCYCLE").name("Motorcycle").description("Two-wheelers & scooters").isActive(true).build(),
                    VehicleTypeConfig.builder().code("THREE_WHEELER").name("Three-Wheeler").description("Tuk-tuk / auto rickshaw").isActive(true).build(),
                    VehicleTypeConfig.builder().code("LORRY").name("Lorry / Truck").description("Commercial goods carrier").isActive(true).build(),
                    VehicleTypeConfig.builder().code("BUS").name("Bus / Coach").description("Public or private passenger bus").isActive(true).build()
            ));
            log.info("Seeded default Sri Lankan vehicle types");
        }
        if (coverTypeRepo.count() == 0) {
            coverTypeRepo.saveAll(List.of(
                    CoverTypeConfig.builder().code("COMPREHENSIVE").name("Comprehensive Cover").description("Full own-damage, theft, fire & third-party liability").isActive(true).build(),
                    CoverTypeConfig.builder().code("THIRD_PARTY").name("Third-Party Only").description("Mandatory statutory third-party injury & property cover").isActive(true).build(),
                    CoverTypeConfig.builder().code("THIRD_PARTY_FIRE_THEFT").name("Third-Party Fire & Theft").description("Third-party liability plus fire & theft protection").isActive(true).build()
            ));
            log.info("Seeded default Sri Lankan cover types");
        }
    }

    private void seedDefaultSystemSettings() {
        List<SystemSetting> defaults = List.of(
                SystemSetting.builder().settingKey("company_name").settingValue("ClaimEase Insurance").category("GENERAL").label("Company Name").description("Displayed across portal headers, emails, and printable vouchers").isSecret(false).build(),
                SystemSetting.builder().settingKey("company_tagline").settingValue("Sri Lanka Vehicle Insurance Claims").category("GENERAL").label("Company Tagline").description("Subtitle displayed on auth pages and vouchers").isSecret(false).build(),
                SystemSetting.builder().settingKey("support_hotline").settingValue("+94 11 200 0000").category("GENERAL").label("24/7 Accident Hotline").description("Emergency hotline shown to policyholders").isSecret(false).build(),
                SystemSetting.builder().settingKey("support_email").settingValue("support@claimease.lk").category("GENERAL").label("Support Email").description("Customer support contact email").isSecret(false).build(),
                SystemSetting.builder().settingKey("currency_prefix").settingValue("Rs.").category("GENERAL").label("Currency Prefix").description("Default currency symbol used across the platform").isSecret(false).build(),

                SystemSetting.builder().settingKey("assessor_max_gps_radius_km").settingValue("100").category("CLAIMS").label("Assessor Auto-Dispatch Max Radius (km)").description("Maximum Haversine GPS distance before falling back to Sri Lankan district matching").isSecret(false).build(),
                SystemSetting.builder().settingKey("fraud_early_claim_days").settingValue("14").category("CLAIMS").label("Early / Pre-Expiry Fraud Window (Days)").description("Flag claims filed within this many days of policy start or expiry").isSecret(false).build(),
                SystemSetting.builder().settingKey("fraud_high_payout_ratio_percent").settingValue("80").category("CLAIMS").label("High Payout Ratio Alert (%)").description("Flag claims whose recommended payout reaches this % of sum insured").isSecret(false).build(),
                SystemSetting.builder().settingKey("fraud_frequency_months").settingValue("6").category("CLAIMS").label("Repeat Claim Frequency Window (Months)").description("Lookback period for flagging multiple claims on the same vehicle").isSecret(false).build(),
                SystemSetting.builder().settingKey("policy_renewal_reminder_days").settingValue("30").category("CLAIMS").label("Policy Renewal Reminder Window (Days)").description("Days before policy expiry to show renewal reminders").isSecret(false).build(),

                SystemSetting.builder().settingKey("sms_gateway").settingValue("mock").category("SMSGO").label("SMS Gateway Mode").description("Use 'mock' for local testing or 'smsgo' for live SMSGo API dispatch").isSecret(false).build(),
                SystemSetting.builder().settingKey("smsgo_api_url").settingValue("https://api.smsgo.lk/api/v1/sms/send").category("SMSGO").label("SMSGo API Endpoint URL").description("POST endpoint for SMSGo gateway").isSecret(false).build(),
                SystemSetting.builder().settingKey("smsgo_api_key").settingValue("").category("SMSGO").label("SMSGo X-API-Key").description("Secret API key sent in X-API-Key header").isSecret(true).build(),
                SystemSetting.builder().settingKey("smsgo_mask").settingValue("ClaimEase").category("SMSGO").label("SMSGo Sender Mask").description("Registered sender ID mask (e.g. ClaimEase)").isSecret(false).build(),

                SystemSetting.builder().settingKey("mail_enabled").settingValue("false").category("EMAIL").label("Enable Live SMTP Email").description("Set 'true' to send real emails via SMTP or 'false' for mock logging").isSecret(false).build(),
                SystemSetting.builder().settingKey("mail_host").settingValue("smtp.gmail.com").category("EMAIL").label("SMTP Host").description("SMTP server hostname (e.g. smtp.gmail.com, smtp.zoho.com, mail.dsrzone.com)").isSecret(false).build(),
                SystemSetting.builder().settingKey("mail_port").settingValue("587").category("EMAIL").label("SMTP Port").description("587 for STARTTLS (recommended) or 465 for SSL").isSecret(false).build(),
                SystemSetting.builder().settingKey("mail_username").settingValue("").category("EMAIL").label("SMTP Username / Email").description("SMTP login email address (e.g. yourname@gmail.com)").isSecret(false).build(),
                SystemSetting.builder().settingKey("mail_password").settingValue("").category("EMAIL").label("SMTP Password / App Password").description("Gmail 16-character App Password or SMTP password").isSecret(true).build(),
                SystemSetting.builder().settingKey("mail_from").settingValue("noreply@claimease.lk").category("EMAIL").label("Sender From Address").description("Email address shown in the From header (match SMTP username for Gmail)").isSecret(false).build(),

                SystemSetting.builder().settingKey("ai_enabled").settingValue("false").category("AI").label("Enable Live AI Provider").description("Set 'true' to call live OpenAI (ChatGPT) / Gemini Vision API or 'false' for local grounded analysis").isSecret(false).build(),
                SystemSetting.builder().settingKey("ai_provider").settingValue("openai").category("AI").label("AI Provider (openai / gemini)").description("Use 'openai' for ChatGPT (gpt-4o-mini / gpt-4o) or 'gemini' for Google Gemini").isSecret(false).build(),
                SystemSetting.builder().settingKey("gemini_api_key").settingValue("").category("AI").label("AI API Key (OpenAI sk-... or Gemini)").description("Paste your OpenAI ChatGPT API key (sk-...) or Gemini API key (or set OPENAI_API_KEY in Azure)").isSecret(true).build(),
                SystemSetting.builder().settingKey("gemini_model").settingValue("gpt-4o-mini").category("AI").label("AI Model Name").description("OpenAI: gpt-4o-mini (recommended, Vision + JSON) or gpt-4o | Gemini: gemini-2.5-flash").isSecret(false).build(),
                SystemSetting.builder().settingKey("ai_pdpa_strict_mode").settingValue("true").category("AI").label("Sri Lanka PDPA (Act No. 9 of 2022) Zero-PII Mode").description("Strictly strips Name, NIC, Phone, Email, Address, Reg Plate & GPS before any AI call").isSecret(false).build(),
                SystemSetting.builder().settingKey("ai_district_multipliers").settingValue("Colombo:1.15,Gampaha:1.10,Kalutara:1.05,Kandy:1.00,Galle:1.00,DEFAULT:0.92").category("AI").label("District Repair Cost Multipliers").description("Comma-separated district labor/parts cost factors used for DB-grounded AI repair ranges").isSecret(false).build()
        );
        for (SystemSetting s : defaults) {
            if (systemSettingRepository.findBySettingKey(s.getSettingKey()).isEmpty()) {
                systemSettingRepository.save(s);
            }
        }
    }

    private void seedDefaultNotificationTemplates() {
        List<NotificationTemplate> templates = List.of(
                NotificationTemplate.builder()
                        .eventCode("CLAIM_SUBMITTED")
                        .name("Claim Submitted")
                        .description("Sent to policyholder when an accident claim is filed")
                        .smsBody("Dear {customer_name},\nYour claim {claim_number} ({vehicle_reg}) is received. A Field Officer will contact you soon.\nThank you, ClaimEase.")
                        .emailSubject("Claim {claim_number} Received — ClaimEase")
                        .emailBody("Dear {customer_name},\n\nYour vehicle insurance claim {claim_number} for {vehicle_reg} ({district}) has been received.\nA Field Officer will be assigned shortly for your on-site inspection.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("ASSESSOR_ASSIGNED")
                        .name("Field Officer Assigned")
                        .description("Sent when a Field Officer is assigned to inspect the accident")
                        .smsBody("Dear {customer_name},\nField Officer {assessor_name} has been assigned to inspect {claim_number} ({vehicle_reg}).\nThank you, ClaimEase.")
                        .emailSubject("Field Officer Assigned: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nField Officer {assessor_name} has been assigned to inspect claim {claim_number} for vehicle {vehicle_reg}.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("ASSESSMENT_SUBMITTED")
                        .name("Site Inspection Completed")
                        .description("Sent when Field Officer uploads site inspection report")
                        .smsBody("Dear {customer_name},\nSite inspection for {claim_number} ({vehicle_reg}) is complete and sent for review.\nThank you, ClaimEase.")
                        .emailSubject("Site Inspection Completed: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nThe Field Officer inspection report for claim {claim_number} ({vehicle_reg}) has been submitted and forwarded for review.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("ESTIMATE_REQUESTED")
                        .name("Garage Quote Requested")
                        .description("Sent to approved garages invited to submit a repair quote")
                        .smsBody("Dear {customer_name},\nPlease submit a repair quote for {claim_number} ({vehicle_reg}) via the Garage Portal.\nThank you, ClaimEase.")
                        .emailSubject("Repair Quote Request: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nYou have been invited to submit an itemized repair quote for claim {claim_number} ({vehicle_reg}).\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("CLAIM_APPROVED")
                        .name("Claim Approved")
                        .description("Sent when claim payout is approved and repair is authorized")
                        .smsBody("Dear {customer_name},\nYour claim {claim_number} ({vehicle_reg}) is approved for {amount}. Repairs may begin.\nThank you, ClaimEase.")
                        .emailSubject("Claim Approved: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nYour claim {claim_number} for {vehicle_reg} has been approved for {amount}. Repairs may now proceed.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("CLAIM_REJECTED")
                        .name("Claim Rejected")
                        .description("Sent to policyholder with clear rejection reason")
                        .smsBody("Dear {customer_name},\nYour claim {claim_number} ({vehicle_reg}) could not be approved. Reason: {reason}\nThank you, ClaimEase.")
                        .emailSubject("Claim Decision Notice: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nWe regret to inform you that claim {claim_number} ({vehicle_reg}) could not be approved.\nReason: {reason}\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("SUSPICIOUS_FLAGGED")
                        .name("Suspicious Claim Alert")
                        .description("Sent to Claims Managers when a claim is flagged for verification")
                        .smsBody("Dear {customer_name},\nClaim {claim_number} ({vehicle_reg}) has been flagged for manager verification.\nThank you, ClaimEase.")
                        .emailSubject("Verification Required: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nClaim {claim_number} ({vehicle_reg}) has been flagged for manager verification.\nDetails: {reason}\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("PAYMENT_RECORDED")
                        .name("Payment Settled")
                        .description("Sent when final payout is recorded and claim is settled")
                        .smsBody("Dear {customer_name},\nYour claim {claim_number} has been settled and paid ({amount}).\nThank you, ClaimEase.")
                        .emailSubject("Claim Settled & Paid: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nYour claim {claim_number} ({vehicle_reg}) has been settled with a payout of {amount}.\nYou can download your settlement voucher from the ClaimEase portal.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("ESTIMATE_SUBMITTED")
                        .name("Garage Quote Submitted")
                        .description("Sent to Claims Officer when a garage submits a repair quote")
                        .smsBody("Dear {customer_name},\nA garage repair quote has been submitted for {claim_number} ({vehicle_reg}).\nThank you, ClaimEase.")
                        .emailSubject("Garage Quote Received: {claim_number}")
                        .emailBody("Dear {customer_name},\n\n{reason}\nPlease review and compare quotes for claim {claim_number} ({vehicle_reg}) in the Claims Officer portal.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("APPROVAL_REQUIRED")
                        .name("Manager Approval Required")
                        .description("Sent to Claims Managers / Approvers when a claim requires tier approval")
                        .smsBody("Dear {customer_name},\nClaim {claim_number} ({vehicle_reg}) for {amount} is ready for your approval.\nThank you, ClaimEase.")
                        .emailSubject("Approval Required: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nClaim {claim_number} for vehicle {vehicle_reg} ({amount}) has been routed for your approval.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("CLAIM_RETURNED")
                        .name("Claim Returned for Revision")
                        .description("Sent to Claims Officer when a manager returns a claim for revision")
                        .smsBody("Dear {customer_name},\nClaim {claim_number} ({vehicle_reg}) was returned for revision. Note: {reason}\nThank you, ClaimEase.")
                        .emailSubject("Claim Returned for Revision: {claim_number}")
                        .emailBody("Dear {customer_name},\n\nClaim {claim_number} ({vehicle_reg}) was returned for revision.\nComments: {reason}\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("FINAL_BILL_SUBMITTED")
                        .name("Final Repair Bill Submitted")
                        .description("Sent when garage completes repairs and submits the final invoice")
                        .smsBody("Dear {customer_name},\nRepairs for {claim_number} ({vehicle_reg}) are complete. Final bill sent for payout.\nThank you, ClaimEase.")
                        .emailSubject("Final Repair Bill Submitted: {claim_number}")
                        .emailBody("Dear {customer_name},\n\n{reason}\nRepairs for claim {claim_number} ({vehicle_reg}) are complete and the final bill has been submitted for settlement.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build(),
                NotificationTemplate.builder()
                        .eventCode("CLAIM_STATUS_UPDATE")
                        .name("Claim Update")
                        .description("Sent to policyholder for intermediate workflow updates")
                        .smsBody("Dear {customer_name},\nThere is a new update on your claim {claim_number} ({vehicle_reg}). Check the app.\nThank you, ClaimEase.")
                        .emailSubject("New Update on Claim {claim_number}")
                        .emailBody("Dear {customer_name},\n\nThere is a new update on your claim {claim_number} for vehicle {vehicle_reg}. Please check the ClaimEase app for details.\n\nThank you,\nClaimEase Team")
                        .smsEnabled(true).emailEnabled(true).build()
        );
        int seeded = 0;
        int upgraded = 0;
        for (NotificationTemplate tpl : templates) {
            var existingOpt = templateRepository.findByEventCodeIgnoreCase(tpl.getEventCode());
            if (existingOpt.isEmpty()) {
                templateRepository.save(tpl);
                seeded++;
            } else {
                NotificationTemplate existing = existingOpt.get();
                // Auto-upgrade any legacy templates containing [Step ...], [Tag], or raw {status}
                String body = existing.getSmsBody() == null ? "" : existing.getSmsBody();
                if (body.isBlank() || !body.contains("\n") || body.contains("[") || body.contains("{status}")) {
                    existing.setName(tpl.getName());
                    existing.setDescription(tpl.getDescription());
                    existing.setSmsBody(tpl.getSmsBody());
                    existing.setEmailSubject(tpl.getEmailSubject());
                    existing.setEmailBody(tpl.getEmailBody());
                    templateRepository.save(existing);
                    upgraded++;
                }
            }
        }
        if (seeded > 0 || upgraded > 0) {
            log.info("Notification templates synced: {} seeded, {} upgraded to clean natural 3-line SMS format", seeded, upgraded);
        }
    }

    private void seedSampleNotificationLogs() {
        if (notificationLogRepository.count() > 0) return;
        notificationLogRepository.saveAll(List.of(
                NotificationLog.builder()
                        .channel(NotificationChannel.SMS)
                        .eventCode("PAYMENT_RECORDED")
                        .claimNumber("CLM-1")
                        .recipientName("Kamal Fernando")
                        .recipientTarget("+94775556677")
                        .subject("SMS Alert (ClaimEase)")
                        .message("ClaimEase: Claim CLM-2026-10001 is SETTLED & PAID (Rs. 185,000.00). Thank you for insuring with us.")
                        .status(DispatchStatus.MOCK_SENT)
                        .providerResponse("Seeded demo SMSGo log")
                        .build(),
                NotificationLog.builder()
                        .channel(NotificationChannel.EMAIL)
                        .eventCode("CLAIM_APPROVED")
                        .claimNumber("CLM-1")
                        .recipientName("Kamal Fernando")
                        .recipientTarget("customer1@claimease.lk")
                        .subject("Claim Approved: CLM-2026-10001")
                        .message("Your claim CLM-2026-10001 for WP CAB-4582 has been approved for Rs. 185,000.00.")
                        .status(DispatchStatus.MOCK_SENT)
                        .providerResponse("Seeded demo Email log")
                        .build(),
                NotificationLog.builder()
                        .channel(NotificationChannel.SMS)
                        .eventCode("SUSPICIOUS_FLAGGED")
                        .claimNumber("CLM-3")
                        .recipientName("Nimal Perera")
                        .recipientTarget("+94771112233")
                        .subject("SMS Alert (ClaimEase)")
                        .message("ClaimEase ALERT: Claim CLM-2026-10003 (WP CAB-4582) has been flagged suspicious. Immediate manager review required.")
                        .status(DispatchStatus.MOCK_SENT)
                        .providerResponse("Seeded demo SMSGo log")
                        .build()
        ));
    }

    private User seedAdminUser() {
        return userRepository.findByEmailIgnoreCase(adminEmail).orElseGet(() -> {
            User admin = User.builder()
                    .fullName(adminName)
                    .email(adminEmail)
                    .passwordHash(passwordEncoder.encode(adminPassword))
                    .phone(adminPhone)
                    .role(Role.ADMIN)
                    .isActive(true)
                    .build();
            User saved = userRepository.save(admin);
            log.info("Seeded default Admin account: {}", adminEmail);
            return saved;
        });
    }

    private List<ApprovalRule> seedDefaultApprovalRules() {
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
            List<ApprovalRule> saved = approvalRuleRepository.saveAll(defaults);
            log.info("Seeded {} default approval rules", saved.size());
            return saved;
        }
        return approvalRuleRepository.findAllByOrderByLevelOrderAsc();
    }

    private void seedDemoData(User admin, List<ApprovalRule> rules) {
        if (policyRepository.count() > 0) {
            log.info("Demo data already exists — skipping demo seeding.");
            return;
        }

        String demoPass = passwordEncoder.encode("Password@123");

        // 1. Internal Staff & Policyholders
        User manager = createUser("Nimal Perera", "manager@claimease.lk", demoPass, "+94771112233", null, Role.CLAIMS_MANAGER);
        User officer = createUser("Sanduni Silva", "officer@claimease.lk", demoPass, "+94772223344", null, Role.CLAIMS_OFFICER);
        User assessorColomboUser = createUser("Kasun Bandara", "assessor.colombo@claimease.lk", demoPass, "+94773334455", null, Role.ASSESSOR);
        User assessorKandyUser = createUser("Chamara Jayawardena", "assessor.kandy@claimease.lk", demoPass, "+94774445566", null, Role.ASSESSOR);
        User garageColomboUser = createUser("Lanka Auto Care", "garage.colombo@claimease.lk", demoPass, "+94112345678", null, Role.GARAGE);
        User garageKandyUser = createUser("Kandy Motors & Bodywork", "garage.kandy@claimease.lk", demoPass, "+94812234567", null, Role.GARAGE);
        User customer1 = createUser("Kamal Fernando", "customer1@claimease.lk", demoPass, "+94775556677", "199212345678", Role.POLICYHOLDER);
        User customer2 = createUser("Dilini Wickramasinghe", "customer2@claimease.lk", demoPass, "+94776667788", "199687654321", Role.POLICYHOLDER);

        // 2. Assessors
        Assessor assessorColombo = assessorRepository.save(Assessor.builder()
                .user(assessorColomboUser)
                .district("Colombo")
                .currentLat(6.9271)
                .currentLng(79.8612)
                .availabilityStatus(AvailabilityStatus.AVAILABLE)
                .build());

        Assessor assessorKandy = assessorRepository.save(Assessor.builder()
                .user(assessorKandyUser)
                .district("Kandy")
                .currentLat(7.2906)
                .currentLng(80.6337)
                .availabilityStatus(AvailabilityStatus.AVAILABLE)
                .build());

        // 3. Approved Garages
        Garage garageColombo = garageRepository.save(Garage.builder()
                .user(garageColomboUser)
                .name("Lanka Auto Care")
                .registrationNo("PV-004512")
                .district("Colombo")
                .address("No. 45, Baseline Road, Colombo 09")
                .latitude(6.9344)
                .longitude(79.8781)
                .contactPhone("+94112345678")
                .isApproved(true)
                .build());

        Garage garageKandy = garageRepository.save(Garage.builder()
                .user(garageKandyUser)
                .name("Kandy Motors & Bodywork")
                .registrationNo("PV-008821")
                .district("Kandy")
                .address("No. 112, Peradeniya Road, Kandy")
                .latitude(7.2812)
                .longitude(80.6251)
                .contactPhone("+94812234567")
                .isApproved(true)
                .build());

        // 4. Policies
        Policy policy1 = policyRepository.save(Policy.builder()
                .policyNumber("POL-1")
                .policyholder(customer1)
                .holderName(customer1.getFullName())
                .holderNic(customer1.getNicNumber())
                .vehicleRegNo("WP CAB-4582")
                .vehicleType("CAR")
                .vehicleMake("Toyota")
                .vehicleModel("Axio")
                .vehicleYear(2019)
                .coverType("COMPREHENSIVE")
                .coverAmount(new BigDecimal("6500000.00"))
                .excessAmount(new BigDecimal("25000.00"))
                .startDate(LocalDate.now().minusMonths(4))
                .endDate(LocalDate.now().plusMonths(8))
                .status(PolicyStatus.ACTIVE)
                .build());

        Policy policy2 = policyRepository.save(Policy.builder()
                .policyNumber("POL-2")
                .policyholder(customer2)
                .holderName(customer2.getFullName())
                .holderNic(customer2.getNicNumber())
                .vehicleRegNo("CP BAA-7721")
                .vehicleType("SUV")
                .vehicleMake("Honda")
                .vehicleModel("Vezel")
                .vehicleYear(2021)
                .coverType("COMPREHENSIVE")
                .coverAmount(new BigDecimal("9000000.00"))
                .excessAmount(new BigDecimal("35000.00"))
                .startDate(LocalDate.now().minusMonths(2))
                .endDate(LocalDate.now().plusMonths(10))
                .status(PolicyStatus.ACTIVE)
                .build());

        // Unlinked policy for testing "Link Policy" flow as customer1
        policyRepository.save(Policy.builder()
                .policyNumber("POL-3")
                .policyholder(null)
                .holderName(customer1.getFullName())
                .holderNic(customer1.getNicNumber())
                .vehicleRegNo("WP KQ-9910")
                .vehicleType("THREE_WHEELER")
                .vehicleMake("Bajaj")
                .vehicleModel("RE 4S")
                .vehicleYear(2020)
                .coverType("THIRD_PARTY")
                .coverAmount(new BigDecimal("1200000.00"))
                .excessAmount(new BigDecimal("10000.00"))
                .startDate(LocalDate.now().minusMonths(1))
                .endDate(LocalDate.now().plusMonths(11))
                .status(PolicyStatus.ACTIVE)
                .build());

        ApprovalRule tier2Rule = rules.stream()
                .filter(r -> r.getRequiredRole() == Role.CLAIMS_MANAGER)
                .findFirst()
                .orElse(null);

        // 5. Claim 1 — PAID (Full settled lifecycle for Manager Analytics)
        Claim claim1 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-1")
                .policy(policy1)
                .policyholder(customer1)
                .accidentDate(LocalDateTime.now().minusDays(12))
                .accidentLat(6.9147)
                .accidentLng(79.8631)
                .district("Colombo")
                .locationAddress("Town Hall Junction, Colombo 07")
                .description("Rear-end collision at traffic light causing rear bumper and tail light damage.")
                .policeReportNo("PR-CMB-2026-112")
                .status(ClaimStatus.PAID)
                .policyCheckPassed(true)
                .policyCheckNotes("Cover Type: COMPREHENSIVE | Max Cover: Rs. 6500000.00 | Excess: Rs. 25000.00")
                .assignedAssessor(assessorColombo)
                .assignedOfficer(officer)
                .recommendedAmount(new BigDecimal("185000.00"))
                .approvedAmount(new BigDecimal("185000.00"))
                .createdAt(Instant.now().minus(12, ChronoUnit.DAYS))
                .settledAt(Instant.now().minus(4, ChronoUnit.DAYS))
                .build());

        assessorReportRepository.save(AssessorReport.builder()
                .claim(claim1)
                .assessor(assessorColombo)
                .siteVisitTime(LocalDateTime.now().minusDays(11))
                .damageSeverity(DamageSeverity.MODERATE)
                .damageDescription("Rear bumper crushed, left tail lamp shattered, minor boot lid dent.")
                .estimatedRepairCost(new BigDecimal("195000.00"))
                .recommendation(AssessmentRecommendation.PROCEED_WITH_REPAIR)
                .notes("Damage matches policyholder statement.")
                .build());

        GarageEstimate est1 = buildSubmittedEstimate(claim1, garageColombo, EstimateStatus.SELECTED, 5,
                List.of(
                        item(LineItemCategory.PARTS, "Rear Bumper OEM", 1, "115000.00"),
                        item(LineItemCategory.PARTS, "Rear Left Tail Light", 1, "35000.00"),
                        item(LineItemCategory.PAINT, "Pearl White Bumper Respray", 1, "30000.00"),
                        item(LineItemCategory.LABOR, "Panel Alignment & Fitting", 1, "30000.00")
                ));
        claim1.setSelectedEstimateId(est1.getId());
        claimRepository.save(claim1);

        finalBillRepository.save(FinalBill.builder()
                .claim(claim1)
                .garage(garageColombo)
                .estimate(est1)
                .finalAmount(new BigDecimal("185000.00"))
                .invoiceUrl("https://res.cloudinary.com/demo/image/upload/sample.jpg")
                .status(FinalBillStatus.VERIFIED)
                .build());

        paymentRepository.save(Payment.builder()
                .claim(claim1)
                .recipientType(RecipientType.GARAGE)
                .recipientName(garageColombo.getName())
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .referenceNumber("BOC-TXN-992811")
                .amount(new BigDecimal("185000.00"))
                .paidBy(manager)
                .paidAt(Instant.now().minus(4, ChronoUnit.DAYS))
                .build());

        // 6. Claim 2 — PENDING_APPROVAL (Ready for Manager Approval Queue + Side-by-Side Comparison)
        Claim claim2 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-2")
                .policy(policy2)
                .policyholder(customer2)
                .accidentDate(LocalDateTime.now().minusDays(5))
                .accidentLat(7.2906)
                .accidentLng(80.6337)
                .district("Kandy")
                .locationAddress("Near Kandy Lake Roundabout, Kandy")
                .description("Side impact while merging; front left fender, headlight, and door panel damaged.")
                .policeReportNo("PR-KDY-2026-408")
                .status(ClaimStatus.PENDING_APPROVAL)
                .policyCheckPassed(true)
                .policyCheckNotes("Cover Type: COMPREHENSIVE | Max Cover: Rs. 9000000.00 | Excess: Rs. 35000.00")
                .assignedAssessor(assessorKandy)
                .assignedOfficer(officer)
                .recommendedAmount(new BigDecimal("240000.00"))
                .createdAt(Instant.now().minus(5, ChronoUnit.DAYS))
                .build());

        assessorReportRepository.save(AssessorReport.builder()
                .claim(claim2)
                .assessor(assessorKandy)
                .siteVisitTime(LocalDateTime.now().minusDays(4))
                .damageSeverity(DamageSeverity.MODERATE)
                .damageDescription("Front left fender bent, LED headlamp cracked, left front door scratched.")
                .estimatedRepairCost(new BigDecimal("260000.00"))
                .recommendation(AssessmentRecommendation.PROCEED_WITH_REPAIR)
                .build());

        GarageEstimate est2a = buildSubmittedEstimate(claim2, garageKandy, EstimateStatus.SELECTED, 6,
                List.of(
                        item(LineItemCategory.PARTS, "Front Left Fender + LED Headlamp", 1, "195000.00"),
                        item(LineItemCategory.PAINT, "Metallic Grey Paint Blend", 1, "45000.00"),
                        item(LineItemCategory.LABOR, "Tinkering & Refitting", 1, "35000.00")
                ));
        buildSubmittedEstimate(claim2, garageColombo, EstimateStatus.NOT_SELECTED, 8,
                List.of(
                        item(LineItemCategory.PARTS, "Front Left Fender + LED Headlamp", 1, "230000.00"),
                        item(LineItemCategory.PAINT, "Full Side Panel Paint", 1, "55000.00"),
                        item(LineItemCategory.LABOR, "Labor & Calibration", 1, "45000.00")
                ));
        claim2.setSelectedEstimateId(est2a.getId());
        claimRepository.save(claim2);

        claimApprovalRepository.save(ClaimApproval.builder()
                .claim(claim2)
                .rule(tier2Rule)
                .requiredRole(Role.CLAIMS_MANAGER)
                .levelOrder(2)
                .decision(ApprovalDecision.PENDING)
                .build());

        // 7. Claim 3 — FLAGGED SUSPICIOUS + ESTIMATES_REQUESTED (Manager Suspicious Queue + Garage Request)
        Claim claim3 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-3")
                .policy(policy1)
                .policyholder(customer1)
                .accidentDate(LocalDateTime.now().minusDays(2))
                .accidentLat(6.8649)
                .accidentLng(79.8997)
                .district("Colombo")
                .locationAddress("Nugegoda Flyover, Colombo")
                .description("Front bumper and radiator damage claimed after hitting a roadside barrier.")
                .status(ClaimStatus.ESTIMATES_REQUESTED)
                .policyCheckPassed(true)
                .policyCheckNotes("Cover Type: COMPREHENSIVE | Max Cover: Rs. 6500000.00 | Excess: Rs. 25000.00")
                .assignedAssessor(assessorColombo)
                .assignedOfficer(officer)
                .isSuspicious(true)
                .suspiciousStatus(SuspiciousStatus.FLAGGED)
                .suspiciousCategory("INCONSISTENT_DAMAGE")
                .suspiciousReason("Old rust visible on radiator mountings; damage appears pre-existing.")
                .suspiciousFlaggedBy(assessorColomboUser)
                .build());

        estimateRepository.save(GarageEstimate.builder()
                .claim(claim3)
                .garage(garageColombo)
                .status(EstimateStatus.REQUESTED)
                .build());

        // 8. Claim 4 — ASSESSOR_ASSIGNED (Ready for Assessor Field Console)
        Claim claim4 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-4")
                .policy(policy2)
                .policyholder(customer2)
                .accidentDate(LocalDateTime.now().minusHours(6))
                .accidentLat(7.2955)
                .accidentLng(80.6356)
                .district("Kandy")
                .locationAddress("Dalada Veediya, Kandy")
                .description("Side mirror and right fender scraped by a passing bus.")
                .status(ClaimStatus.ASSESSOR_ASSIGNED)
                .policyCheckPassed(true)
                .policyCheckNotes("Cover Type: COMPREHENSIVE | Max Cover: Rs. 9000000.00 | Excess: Rs. 35000.00")
                .assignedAssessor(assessorKandy)
                .build());

        // 9. Notifications & Audit Logs
        notificationRepository.saveAll(List.of(
                Notification.builder()
                        .user(manager)
                        .claim(claim2)
                        .title("Approval Required: CLM-2026-10002")
                        .message("Claim CLM-2026-10002 (Rs. 240,000.00) requires Claims Manager approval.")
                        .type(NotificationType.APPROVAL_REQUIRED)
                        .build(),
                Notification.builder()
                        .user(manager)
                        .claim(claim3)
                        .title("Suspicious Claim Flagged: CLM-2026-10003")
                        .message("Assessor Kasun Bandara flagged CLM-2026-10003 for inconsistent damage.")
                        .type(NotificationType.SUSPICIOUS_FLAG)
                        .build(),
                Notification.builder()
                        .user(assessorKandyUser)
                        .claim(claim4)
                        .title("New Accident Case Assigned: CLM-2026-10004")
                        .message("Inspect CP BAA-7721 at Dalada Veediya, Kandy.")
                        .type(NotificationType.ASSIGNMENT)
                        .build(),
                Notification.builder()
                        .user(customer1)
                        .claim(claim1)
                        .title("Claim Settled & Paid: CLM-2026-10001")
                        .message("Payment of Rs. 185,000.00 (Ref: BOC-TXN-992811) settled to Lanka Auto Care.")
                        .type(NotificationType.PAYMENT)
                        .build()
        ));

        auditLogRepository.saveAll(List.of(
                AuditLog.builder()
                        .entityType("CLAIM").entityId(claim1.getId()).action("PAYMENT_RECORDED")
                        .performedBy(manager).performedByName(manager.getFullName()).performedRole(Role.CLAIMS_MANAGER.name())
                        .oldValue("FINAL_BILL_SUBMITTED").newValue("PAID | Rs. 185000.00")
                        .reason("Bank transfer BOC-TXN-992811").build(),
                AuditLog.builder()
                        .entityType("CLAIM").entityId(claim2.getId()).action("ESTIMATE_SELECTED")
                        .performedBy(officer).performedByName(officer.getFullName()).performedRole(Role.CLAIMS_OFFICER.name())
                        .oldValue("ESTIMATES_SUBMITTED").newValue("PENDING_APPROVAL | Rs. 240000.00")
                        .reason("Lowest quote from Kandy Motors & Bodywork").build(),
                AuditLog.builder()
                        .entityType("CLAIM").entityId(claim3.getId()).action("FLAGGED_SUSPICIOUS")
                        .performedBy(assessorColomboUser).performedByName(assessorColomboUser.getFullName()).performedRole(Role.ASSESSOR.name())
                        .oldValue("NONE").newValue("FLAGGED (INCONSISTENT_DAMAGE)")
                        .reason("Old rust visible on radiator mountings").build(),
                AuditLog.builder()
                        .entityType("POLICY").entityId(policy1.getId()).action("POLICY_CREATED")
                        .performedBy(admin).performedByName(admin.getFullName()).performedRole(Role.ADMIN.name())
                        .newValue("POL-2026-100001 (WP CAB-4582)").reason("Demo data seed").build()
        ));

        log.info("Seeded full Sri Lankan demo dataset (9 users, 2 assessors, 2 garages, 3 policies, 4 claims).");
    }

    private User createUser(String name, String email, String passHash, String phone, String nic, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                userRepository.save(User.builder()
                        .fullName(name)
                        .email(email)
                        .passwordHash(passHash)
                        .phone(phone)
                        .nicNumber(nic)
                        .role(role)
                        .isActive(true)
                        .build()));
    }

    private GarageEstimate buildSubmittedEstimate(
            Claim claim, Garage garage, EstimateStatus status, int days, List<EstimateLineItem> items
    ) {
        BigDecimal total = items.stream()
                .map(EstimateLineItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        GarageEstimate est = GarageEstimate.builder()
                .claim(claim)
                .garage(garage)
                .status(status)
                .totalAmount(total)
                .estimatedDays(days)
                .submittedAt(Instant.now().minus(3, ChronoUnit.DAYS))
                .build();

        for (EstimateLineItem li : items) {
            li.setEstimate(est);
            est.getLineItems().add(li);
        }
        return estimateRepository.save(est);
    }

    private EstimateLineItem item(LineItemCategory category, String desc, int qty, String unitPrice) {
        BigDecimal price = new BigDecimal(unitPrice);
        return EstimateLineItem.builder()
                .category(category)
                .description(desc)
                .quantity(qty)
                .unitPrice(price)
                .lineTotal(price.multiply(BigDecimal.valueOf(qty)))
                .build();
    }

    /**
     * Seeds realistic Sri Lankan 2026 Motor Vehicle Repair Cost Benchmarks (LKR)
     * across Car, SUV, Van, Motorcycle, Three-Wheeler, and Commercial vehicles
     * so AI damage assessment & quote audits have accurate regional cost grounding from Day 1.
     */
    private void seedSriLankaRepairBenchmarks() {
        if (repairCostBenchmarkRepository.count() > 0) {
            return;
        }
        List<RepairCostBenchmark> benchmarks = List.of(
                // CAR (Toyota Axio / Premio / Aqua / Honda Fit / Suzuki WagonR)
                bench("CAR", "FRONT_BUMPER", "FRONT", "Front Bumper Replacement & Paint", "45000", "95000", "165000", "MODERATE"),
                bench("CAR", "REAR_BUMPER", "REAR", "Rear Bumper Replacement & Paint", "40000", "85000", "145000", "MODERATE"),
                bench("CAR", "HEADLAMP", "FRONT", "LED/Halogen Headlamp Assembly", "35000", "85000", "185000", "MODERATE"),
                bench("CAR", "TAIL_LAMP", "REAR", "Rear Tail Lamp Assembly", "22000", "52000", "110000", "MINOR"),
                bench("CAR", "WINDSCREEN", "FRONT", "Laminated Front Windscreen & Fitting", "55000", "95000", "175000", "MODERATE"),
                bench("CAR", "FRONT_FENDER", "LEFT", "Front Fender Panel Tinkering & Paint", "32000", "68000", "125000", "MODERATE"),
                bench("CAR", "DOOR_PANEL", "RIGHT", "Side Door Panel Repair / Replacement", "38000", "95000", "190000", "MODERATE"),
                bench("CAR", "BONNET_HOOD", "FRONT", "Bonnet / Hood Replacement & Spray", "65000", "135000", "240000", "SEVERE"),
                bench("CAR", "SIDE_MIRROR", "LEFT", "Power Folding Side Mirror Assembly", "18000", "42000", "85000", "MINOR"),
                bench("CAR", "RADIATOR_CORE", "FRONT", "Radiator, AC Condenser & Support Frame", "75000", "165000", "320000", "SEVERE"),
                // SUV (Honda Vezel / CR-V / Toyota Prado / Hilux / Mitsubishi Montero)
                bench("SUV", "FRONT_BUMPER", "FRONT", "SUV Front Bumper & Sensor Calibration", "75000", "155000", "290000", "MODERATE"),
                bench("SUV", "REAR_BUMPER", "REAR", "SUV Rear Bumper & Parking Sensors", "65000", "135000", "250000", "MODERATE"),
                bench("SUV", "HEADLAMP", "FRONT", "SUV Bi-LED Headlamp Unit", "65000", "145000", "295000", "MODERATE"),
                bench("SUV", "DOOR_PANEL", "LEFT", "SUV Side Door & Cladding Repair", "55000", "140000", "275000", "SEVERE"),
                bench("SUV", "SUSPENSION_AXLE", "RIGHT", "Lower Arm, Strut & Wheel Alignment", "85000", "195000", "380000", "SEVERE"),
                // VAN (Toyota HiAce KDH / Nissan Caravan)
                bench("VAN", "FRONT_BUMPER", "FRONT", "Van Front Bumper & Grille", "55000", "115000", "195000", "MODERATE"),
                bench("VAN", "SLIDING_DOOR", "LEFT", "Van Sliding Door Panel & Track", "65000", "150000", "265000", "SEVERE"),
                bench("VAN", "WINDSCREEN", "FRONT", "Van Wide Windscreen Replacement", "65000", "120000", "210000", "MODERATE"),
                // MOTORCYCLE (Bajaj Pulsar / Honda Dio / Yamaha FZ)
                bench("MOTORCYCLE", "FRONT_FORK_FAIRING", "FRONT", "Front Fork, Mudguard & Headlight Cowl", "15000", "38000", "85000", "MODERATE"),
                bench("MOTORCYCLE", "FUEL_TANK_SIDE", "LEFT", "Fuel Tank, Side Fairing & Handlebar", "12000", "32000", "68000", "MINOR"),
                // THREE_WHEELER (Bajaj RE 4S / Piaggio)
                bench("THREE_WHEELER", "FRONT_NOSE_GLASS", "FRONT", "Front Nose Shell, Mudguard & Windscreen", "18000", "45000", "95000", "MODERATE"),
                bench("THREE_WHEELER", "SIDE_BODY_CANOPY", "RIGHT", "Side Body Tinkering, Canopy & Paint", "15000", "38000", "82000", "MINOR"),
                // TRUCK / BUS / COMMERCIAL
                bench("TRUCK", "CAB_FRONT_BUMPER", "FRONT", "Commercial Cab Front Panel & Bumper", "95000", "220000", "450000", "SEVERE"),
                bench("BUS", "BODY_PANEL_GLASS", "LEFT", "Bus Side Body Sheet, Glass & Paint", "110000", "260000", "520000", "SEVERE")
        );
        repairCostBenchmarkRepository.saveAll(benchmarks);
        log.info("Seeded {} Sri Lanka 2026 motor vehicle repair cost benchmarks.", benchmarks.size());
    }

    /**
     * Ensures 1 clean active demo account exists with known Quick-Login credentials
     * for each of the 6 system roles so Quick Demo Login works reliably on both
     * Web Portal and Mobile App without seeding dummy claims or deleting user data.
     */
    private void seedDemoRoleAccounts() {
        upsertDemoUser(adminName, adminEmail, adminPassword, adminPhone, null, Role.ADMIN);
        upsertDemoUser("Nimal Perera", "manager@claimease.lk", "Password@123", "+94771112233", null, Role.CLAIMS_MANAGER);
        upsertDemoUser("Sanduni Silva", "officer@claimease.lk", "Password@123", "+94772223344", null, Role.CLAIMS_OFFICER);
        User fieldOfficerUser = upsertDemoUser("Kasun Bandara", "field.officer@claimease.lk", "Password@123", "+94773334455", null, Role.ASSESSOR);
        User garageUser = upsertDemoUser("Lanka Auto Care", "garage@claimease.lk", "Password@123", "+94112345678", null, Role.GARAGE);
        upsertDemoUser("Kamal Fernando", "customer@claimease.lk", "Password@123", "+94775556677", "199212345678", Role.POLICYHOLDER);

        if (assessorRepository.findByUserId(fieldOfficerUser.getId()).isEmpty()) {
            assessorRepository.save(Assessor.builder()
                    .user(fieldOfficerUser)
                    .district("Colombo")
                    .currentLat(6.9271)
                    .currentLng(79.8612)
                    .availabilityStatus(AvailabilityStatus.AVAILABLE)
                    .build());
        }
        if (garageRepository.findByUserId(garageUser.getId()).isEmpty()) {
            garageRepository.save(Garage.builder()
                    .user(garageUser)
                    .name("Lanka Auto Care")
                    .registrationNo("PV-004512")
                    .district("Colombo")
                    .address("No. 45, Baseline Road, Colombo 09")
                    .latitude(6.9344)
                    .longitude(79.8781)
                    .contactPhone("+94112345678")
                    .isApproved(true)
                    .build());
        }
    }

    private User upsertDemoUser(String name, String email, String rawPassword, String phone, String nic, Role role) {
        return userRepository.findByEmailIgnoreCase(email).map(existing -> {
            boolean dirty = false;
            if (!Boolean.TRUE.equals(existing.getIsActive())) {
                existing.setIsActive(true);
                dirty = true;
            }
            if (existing.getRole() != role) {
                existing.setRole(role);
                dirty = true;
            }
            if (existing.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, existing.getPasswordHash())) {
                existing.setPasswordHash(passwordEncoder.encode(rawPassword));
                dirty = true;
            }
            return dirty ? userRepository.save(existing) : existing;
        }).orElseGet(() -> userRepository.save(User.builder()
                .fullName(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .phone(phone)
                .nicNumber(nic)
                .role(role)
                .isActive(true)
                .build()));
    }

    private RepairCostBenchmark bench(
            String vehicleType, String partCode, String angle, String partName,
            String minCost, String avgCost, String maxCost, String severity
    ) {
        BigDecimal min = new BigDecimal(minCost);
        BigDecimal avg = new BigDecimal(avgCost);
        BigDecimal labor = avg.subtract(min).max(new BigDecimal("12000"));
        return RepairCostBenchmark.builder()
                .vehicleType(vehicleType)
                .partName(partName)
                .angleZone(angle)
                .minCostRs(min)
                .maxCostRs(new BigDecimal(maxCost))
                .typicalLaborRs(labor)
                .build();
    }
}
