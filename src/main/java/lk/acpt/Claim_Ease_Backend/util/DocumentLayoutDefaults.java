package lk.acpt.Claim_Ease_Backend.util;

import lk.acpt.Claim_Ease_Backend.entity.DocumentLayout;

import java.util.List;
import java.util.Optional;

public final class DocumentLayoutDefaults {

    private DocumentLayoutDefaults() {}

    public static List<DocumentLayout> getAllDefaults() {
        return List.of(
                policyCertificate(),
                claimAcknowledgement(),
                assessorReport(),
                garageWorkOrder(),
                claimRejectionLetter(),
                settlementVoucher(),
                paymentAdvice(),
                auditDossier()
        );
    }

    public static Optional<DocumentLayout> findByCode(String code) {
        return getAllDefaults().stream()
                .filter(d -> d.getLayoutCode().equalsIgnoreCase(code))
                .findFirst();
    }

    private static DocumentLayout policyCertificate() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "MOTOR INSURANCE POLICY SCHEDULE & COVER NOTE",
                    "subtitle": "{{companyName}} • Licensed Motor Insurer (Sri Lanka) • {{companyAddress}} | Hotline: {{companyHotline}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0f172a"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "hdg-1",
                    "type": "HEADING",
                    "text": "1. POLICY & INSURED DETAILS",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#1d4ed8"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Policy Status", "value": "{{policyStatus}}"},
                      {"label": "Policyholder Name", "value": "{{policyholderName}}"},
                      {"label": "NIC / Business Reg No", "value": "{{policyholderNic}}"},
                      {"label": "Contact Phone", "value": "{{policyholderPhone}}"},
                      {"label": "Email Address", "value": "{{policyholderEmail}}"},
                      {"label": "Mailing Address", "value": "{{policyholderAddress}}"},
                      {"label": "Valid Period", "value": "{{policyStartDate}} to {{policyEndDate}}"}
                    ]
                  },
                  {
                    "id": "hdg-2",
                    "type": "HEADING",
                    "text": "2. INSURED VEHICLE & RMV SPECIFICATIONS",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#1d4ed8"
                  },
                  {
                    "id": "kv-2",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Registration No", "value": "{{vehicleRegNo}}"},
                      {"label": "Vehicle Category", "value": "{{vehicleType}}"},
                      {"label": "Make & Model", "value": "{{vehicleMake}} {{vehicleModel}} ({{vehicleYear}})"},
                      {"label": "Chassis Number", "value": "{{chassisNumber}}"},
                      {"label": "Engine Number", "value": "{{engineNumber}}"},
                      {"label": "Color / Fuel / CC", "value": "{{vehicleColor}} • {{fuelType}} • {{engineCapacityCc}} cc"}
                    ]
                  },
                  {
                    "id": "hdg-3",
                    "type": "HEADING",
                    "text": "3. COVERAGE & PREMIUM SCHEDULE",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#1d4ed8"
                  },
                  {
                    "id": "kv-3",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": true,
                    "rows": [
                      {"label": "Cover Type", "value": "{{coverType}}"},
                      {"label": "Sum Insured (Cover Amount)", "value": "{{coverAmount}}"},
                      {"label": "Compulsory Excess", "value": "{{excessAmount}}"},
                      {"label": "Annual Premium", "value": "{{annualPremium}}"},
                      {"label": "No Claim Bonus (NCB)", "value": "{{noClaimBonusPercent}}%"},
                      {"label": "Issue Date", "value": "{{todayDate}}"}
                    ]
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "Special Conditions & Endorsements: {{specialConditions}}. This Policy Schedule certifies that the above vehicle is insured in accordance with the Motor Traffic Act of Sri Lanka and the terms of the ClaimEase Motor Insurance Policy.",
                    "fontSize": 10,
                    "bold": false,
                    "italic": true,
                    "align": "left",
                    "color": "#334155"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Authorized Underwriter", "subtext": "{{companyName}}"},
                      {"role": "Policyholder Acknowledgement", "subtext": "{{policyholderName}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("POLICY_CERTIFICATE")
                .name("Policy Certificate & Cover Note")
                .description("Official motor insurance policy schedule with RMV vehicle details, sum insured, and coverage terms.")
                .category("POLICY")
                .stageLabel("Policy Issuance / Step 1")
                .pageSize("A4")
                .accentColor("#1d4ed8")
                .showLogo(true)
                .showBorder(true)
                .footerText("Computer-generated official Policy Schedule • {{companyName}} • Printed on {{todayDate}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout claimAcknowledgement() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "ACCIDENT CLAIM ACKNOWLEDGEMENT RECEIPT",
                    "subtitle": "{{companyName}} • Claims Intake Department • {{companyAddress}} | Hotline: {{companyHotline}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0f172a"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "par-0",
                    "type": "PARAGRAPH",
                    "text": "Dear {{policyholderName}}, we confirm that your motor accident claim has been registered in our system. Please quote your Claim Reference Number in all future correspondence.",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#1e293b"
                  },
                  {
                    "id": "hdg-1",
                    "type": "HEADING",
                    "text": "CLAIM & INCIDENT SUMMARY",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0284c7"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Claim Number", "value": "{{claimNumber}}"},
                      {"label": "Current Status", "value": "{{claimStatus}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Vehicle Registration", "value": "{{vehicleRegNo}} ({{vehicleMake}} {{vehicleModel}})"},
                      {"label": "Accident Date & Time", "value": "{{accidentDate}}"},
                      {"label": "Accident District", "value": "{{district}}"},
                      {"label": "Incident Location", "value": "{{locationAddress}}"},
                      {"label": "Police Report No", "value": "{{policeReportNo}}"},
                      {"label": "Assigned Field Assessor", "value": "{{assessorName}} ({{assessorPhone}})"},
                      {"label": "Policy Validation", "value": "{{policyCheckStatus}}"}
                    ]
                  },
                  {
                    "id": "hdg-2",
                    "type": "HEADING",
                    "text": "REPORTED ACCIDENT DESCRIPTION",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0284c7"
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "{{accidentDescription}}",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#334155"
                  },
                  {
                    "id": "par-2",
                    "type": "PARAGRAPH",
                    "text": "Important Notice: Please do not commence major vehicle repairs until our appointed Field Assessor completes the physical inspection and written repair authorization is issued.",
                    "fontSize": 10,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#b45309"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Claims Intake Officer", "subtext": "{{companyName}}"},
                      {"role": "Policyholder / Driver", "subtext": "{{policyholderName}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("CLAIM_ACKNOWLEDGEMENT")
                .name("Claim Acknowledgement Receipt")
                .description("Official receipt issued to policyholders immediately upon accident registration.")
                .category("CLAIM")
                .stageLabel("Step 1 — Accident & Policy")
                .pageSize("A4")
                .accentColor("#0284c7")
                .showLogo(true)
                .showBorder(true)
                .footerText("Claim Acknowledgement • Ref: {{claimNumber}} • {{companyName}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout assessorReport() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "FIELD ASSESSOR SITE INSPECTION REPORT",
                    "subtitle": "{{companyName}} • Motor Technical Assessment Unit • {{companyAddress}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0f172a"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "hdg-1",
                    "type": "HEADING",
                    "text": "1. CASE & ASSESSOR DETAILS",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#4f46e5"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Claim Number", "value": "{{claimNumber}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Vehicle", "value": "{{vehicleRegNo}} — {{vehicleMake}} {{vehicleModel}}"},
                      {"label": "Policyholder", "value": "{{policyholderName}} ({{policyholderPhone}})"},
                      {"label": "Inspecting Assessor", "value": "{{assessorName}}"},
                      {"label": "Inspection Date", "value": "{{assessorSubmittedAt}}"},
                      {"label": "Site GPS Coordinates", "value": "{{assessorGps}}"},
                      {"label": "Damage Severity Rating", "value": "{{damageSeverity}}"},
                      {"label": "Assessor Estimated Cost", "value": "{{assessorEstimatedCost}}"},
                      {"label": "Accident District", "value": "{{district}}"}
                    ]
                  },
                  {
                    "id": "hdg-2",
                    "type": "HEADING",
                    "text": "2. TECHNICAL FINDINGS & DAMAGE DESCRIPTION",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#4f46e5"
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "{{damageDescription}}",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#1e293b"
                  },
                  {
                    "id": "hdg-3",
                    "type": "HEADING",
                    "text": "3. ASSESSOR RECOMMENDATIONS",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#4f46e5"
                  },
                  {
                    "id": "par-2",
                    "type": "PARAGRAPH",
                    "text": "{{assessorRecommendations}}",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#334155"
                  },
                  {
                    "id": "tbl-1",
                    "type": "TABLE",
                    "text": "4. ON-SITE INSPECTION PHOTOGRAPHS",
                    "dataSource": "ASSESSOR_PHOTOS",
                    "fontSize": 11,
                    "bold": true,
                    "color": "#4f46e5"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Field Assessor Signature", "subtext": "{{assessorName}}"},
                      {"role": "Reviewed By Claims Officer", "subtext": "{{companyName}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("ASSESSOR_REPORT")
                .name("Assessor Site Inspection Report")
                .description("Technical inspection report with damage severity, GPS site details, recommendations, and inspection photos.")
                .category("CLAIM")
                .stageLabel("Step 2 — Assessor Inspection")
                .pageSize("A4")
                .accentColor("#4f46e5")
                .showLogo(true)
                .showBorder(true)
                .footerText("Technical Assessment Report • {{claimNumber}} • Confidential")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout garageWorkOrder() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "GARAGE REPAIR AUTHORIZATION & WORK ORDER",
                    "subtitle": "{{companyName}} • Approved Repair Network • {{companyAddress}} | Hotline: {{companyHotline}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0f172a"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "par-0",
                    "type": "PARAGRAPH",
                    "text": "TO: {{selectedGarageName}} ({{selectedGarageAddress}} | Tel: {{selectedGaragePhone}}). You are hereby authorized to carry out approved accident repairs on the vehicle listed below strictly within the approved quotation.",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#1e293b"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Claim Reference", "value": "{{claimNumber}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Vehicle Registration", "value": "{{vehicleRegNo}} ({{vehicleMake}} {{vehicleModel}})"},
                      {"label": "Policyholder", "value": "{{policyholderName}} ({{policyholderPhone}})"},
                      {"label": "Approved Garage", "value": "{{selectedGarageName}}"},
                      {"label": "Authorized Repair Amount", "value": "{{selectedEstimateAmount}}"},
                      {"label": "Estimated Repair Duration", "value": "{{selectedEstimateDays}} Days"},
                      {"label": "Compulsory Policy Excess", "value": "{{excessAmount}}"}
                    ]
                  },
                  {
                    "id": "tbl-1",
                    "type": "TABLE",
                    "text": "APPROVED ITEMIZED PARTS & LABOUR BREAKDOWN",
                    "dataSource": "ESTIMATE_ITEMS",
                    "fontSize": 11,
                    "bold": true,
                    "color": "#0f766e"
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "Terms of Authorization: Any supplementary damages discovered during dismantling require prior written approval from {{companyName}}. Submit the Final Tax Invoice and salvaged parts for inspection upon completion.",
                    "fontSize": 10,
                    "bold": false,
                    "italic": true,
                    "align": "left",
                    "color": "#334155"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Claims Officer Authorization", "subtext": "{{companyName}}"},
                      {"role": "Claims Manager Approval", "subtext": "Approved Date: {{todayDate}}"},
                      {"role": "Garage Acceptance & Stamp", "subtext": "{{selectedGarageName}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("GARAGE_WORK_ORDER")
                .name("Garage Repair Authorization / Work Order")
                .description("Official repair work order addressed to the selected garage with itemized parts and labor table.")
                .category("CLAIM")
                .stageLabel("Step 3 & 4 — Estimates & Approval")
                .pageSize("A4")
                .accentColor("#0f766e")
                .showLogo(true)
                .showBorder(true)
                .footerText("Authorized Work Order • {{claimNumber}} • Valid for {{selectedGarageName}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout claimRejectionLetter() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "FORMAL NOTICE OF CLAIM REJECTION",
                    "subtitle": "{{companyName}} • Claims Review & Compliance • {{companyAddress}} | Hotline: {{companyHotline}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#9f1239"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Date of Notice", "value": "{{todayDate}}"},
                      {"label": "Claim Number", "value": "{{claimNumber}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Vehicle Registration", "value": "{{vehicleRegNo}}"},
                      {"label": "Policyholder Name", "value": "{{policyholderName}}"},
                      {"label": "Accident Date", "value": "{{accidentDate}}"}
                    ]
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "Dear {{policyholderName}}, after careful review of your motor insurance claim ({{claimNumber}}), policy coverage terms, and supporting documentation, we regret to inform you that your claim cannot be admitted for payment.",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#1e293b"
                  },
                  {
                    "id": "hdg-1",
                    "type": "HEADING",
                    "text": "OFFICIAL REASON FOR REJECTION",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#be123c"
                  },
                  {
                    "id": "par-2",
                    "type": "PARAGRAPH",
                    "text": "{{rejectionReason}}",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#881337"
                  },
                  {
                    "id": "par-3",
                    "type": "PARAGRAPH",
                    "text": "If you have additional documentary evidence or wish to request a formal reconsideration, please contact our Claims Escalation Desk within 14 working days quoting reference {{claimNumber}}.",
                    "fontSize": 10,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#475569"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Claims Officer", "subtext": "{{companyName}}"},
                      {"role": "Claims Manager", "subtext": "Date: {{todayDate}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("CLAIM_REJECTION_LETTER")
                .name("Claim Rejection Letter")
                .description("Formal rejection notice stating the exact decision reason and appeal instructions.")
                .category("CLAIM")
                .stageLabel("Rejected Claims")
                .pageSize("A4")
                .accentColor("#be123c")
                .showLogo(true)
                .showBorder(true)
                .footerText("Formal Claims Notice • {{claimNumber}} • {{companyName}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout settlementVoucher() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "CLAIM DISCHARGE & SETTLEMENT VOUCHER",
                    "subtitle": "{{companyName}} • Motor Claims Settlement Division • {{companyAddress}} | Hotline: {{companyHotline}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0f172a"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "hdg-1",
                    "type": "HEADING",
                    "text": "1. CLAIM & VEHICLE SUMMARY",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#1d4ed8"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Claim Number", "value": "{{claimNumber}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Policyholder", "value": "{{policyholderName}} ({{policyholderNic}})"},
                      {"label": "Vehicle", "value": "{{vehicleRegNo}} — {{vehicleMake}} {{vehicleModel}}"},
                      {"label": "Accident Date", "value": "{{accidentDate}}"},
                      {"label": "Approved Garage", "value": "{{selectedGarageName}}"}
                    ]
                  },
                  {
                    "id": "hdg-2",
                    "type": "HEADING",
                    "text": "2. FINANCIAL SETTLEMENT BREAKDOWN",
                    "fontSize": 12,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#1d4ed8"
                  },
                  {
                    "id": "kv-2",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 12,
                    "valueBold": true,
                    "rows": [
                      {"label": "Approved Estimate Amount", "value": "{{selectedEstimateAmount}}"},
                      {"label": "Final Garage Bill Amount", "value": "{{finalBillAmount}}"},
                      {"label": "Policy Compulsory Excess", "value": "{{excessAmount}}"},
                      {"label": "Net Settlement Payable", "value": "{{settlementAmount}}"},
                      {"label": "Payment Reference", "value": "{{paymentReference}}"},
                      {"label": "Settlement Status", "value": "{{claimStatus}}"}
                    ]
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "DISCHARGE DECLARATION: I/We hereby accept the above settlement sum of {{settlementAmount}} in full and final satisfaction and discharge of all claims, demands, and liabilities under Policy {{policyNumber}} arising out of the accident on {{accidentDate}}.",
                    "fontSize": 10,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#1e293b"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Policyholder Signature", "subtext": "{{policyholderName}}"},
                      {"role": "Claims Officer", "subtext": "Verified By"},
                      {"role": "Claims Manager", "subtext": "Authorized Signatory"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("SETTLEMENT_VOUCHER")
                .name("Discharge & Settlement Voucher")
                .description("Full and final discharge voucher for customer signature prior to claim settlement payout.")
                .category("CLAIM")
                .stageLabel("Step 5 — Final Bill & Settlement")
                .pageSize("A4")
                .accentColor("#1d4ed8")
                .showLogo(true)
                .showBorder(true)
                .footerText("Official Settlement Voucher • {{claimNumber}} • {{companyName}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout paymentAdvice() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "OFFICIAL PAYMENT ADVICE & PAYOUT RECEIPT",
                    "subtitle": "{{companyName}} • Finance & Claims Disbursement • {{companyAddress}} | Hotline: {{companyHotline}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#065f46"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "par-0",
                    "type": "PARAGRAPH",
                    "text": "This receipt confirms that {{companyName}} has processed and disbursed the final claim settlement payment detailed below.",
                    "fontSize": 11,
                    "bold": false,
                    "italic": false,
                    "align": "left",
                    "color": "#1e293b"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": true,
                    "rows": [
                      {"label": "Payment Reference No", "value": "{{paymentReference}}"},
                      {"label": "Payment Date", "value": "{{paidAt}}"},
                      {"label": "Payment Method", "value": "{{paymentMethod}}"},
                      {"label": "Amount Paid", "value": "{{paidAmount}}"},
                      {"label": "Claim Number", "value": "{{claimNumber}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Policyholder", "value": "{{policyholderName}}"},
                      {"label": "Vehicle Registration", "value": "{{vehicleRegNo}}"},
                      {"label": "Repairing Garage", "value": "{{selectedGarageName}}"},
                      {"label": "Payment Status", "value": "{{paymentStatus}}"}
                    ]
                  },
                  {
                    "id": "par-1",
                    "type": "PARAGRAPH",
                    "text": "Please retain this Payment Advice for your accounting and tax records. For any remittance inquiries, contact our Finance Desk quoting Reference {{paymentReference}}.",
                    "fontSize": 10,
                    "bold": false,
                    "italic": true,
                    "align": "left",
                    "color": "#334155"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Finance / Disbursement Officer", "subtext": "{{companyName}}"},
                      {"role": "Payee Acknowledgement", "subtext": "Date: {{todayDate}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("PAYMENT_ADVICE")
                .name("Payment Advice & Payout Receipt")
                .description("Official remittance advice and payout confirmation receipt once claim payment is completed.")
                .category("CLAIM")
                .stageLabel("Step 6 — Payment")
                .pageSize("A4")
                .accentColor("#059669")
                .showLogo(true)
                .showBorder(true)
                .footerText("Payment Advice • Ref: {{paymentReference}} • {{companyName}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }

    private static DocumentLayout auditDossier() {
        String blocks = """
                [
                  {
                    "id": "hdr-1",
                    "type": "HEADER",
                    "text": "CLAIM AUDIT TRAIL & COMPLIANCE DOSSIER",
                    "subtitle": "{{companyName}} • Internal Audit & Risk Governance • {{companyAddress}}",
                    "fontSize": 18,
                    "bold": true,
                    "italic": false,
                    "align": "left",
                    "color": "#0f172a"
                  },
                  {
                    "id": "div-1",
                    "type": "DIVIDER"
                  },
                  {
                    "id": "kv-1",
                    "type": "KEY_VALUE_GRID",
                    "columns": 2,
                    "labelFontSize": 9,
                    "labelBold": true,
                    "valueFontSize": 11,
                    "valueBold": false,
                    "rows": [
                      {"label": "Claim Number", "value": "{{claimNumber}}"},
                      {"label": "Current Status", "value": "{{claimStatus}}"},
                      {"label": "Policy Number", "value": "{{policyNumber}}"},
                      {"label": "Policyholder", "value": "{{policyholderName}}"},
                      {"label": "Vehicle", "value": "{{vehicleRegNo}} ({{vehicleType}})"},
                      {"label": "Fraud / Suspicious Status", "value": "{{suspiciousStatus}}"},
                      {"label": "Approved / Paid Amount", "value": "{{settlementAmount}}"},
                      {"label": "Generated On", "value": "{{todayDate}}"}
                    ]
                  },
                  {
                    "id": "tbl-1",
                    "type": "TABLE",
                    "text": "1. UPLOADED EVIDENCE & SUPPORTING DOCUMENTS",
                    "dataSource": "DOCUMENTS",
                    "fontSize": 11,
                    "bold": true,
                    "color": "#334155"
                  },
                  {
                    "id": "tbl-2",
                    "type": "TABLE",
                    "text": "2. IMMUTABLE CHRONOLOGICAL AUDIT LOG",
                    "dataSource": "AUDIT_LOGS",
                    "fontSize": 11,
                    "bold": true,
                    "color": "#334155"
                  },
                  {
                    "id": "sig-1",
                    "type": "SIGNATURES",
                    "labelFontSize": 10,
                    "labelBold": true,
                    "signatures": [
                      {"role": "Prepared By (Claims Officer)", "subtext": "{{companyName}}"},
                      {"role": "Internal Audit / Manager Sign-off", "subtext": "Date: {{todayDate}}"}
                    ]
                  }
                ]
                """;
        return DocumentLayout.builder()
                .layoutCode("AUDIT_DOSSIER")
                .name("Claim Audit & Case Dossier")
                .description("Complete compliance dossier listing all uploaded documents and the immutable chronological audit trail.")
                .category("CLAIM")
                .stageLabel("Step 7 — Docs & Audit Log")
                .pageSize("A4")
                .accentColor("#334155")
                .showLogo(true)
                .showBorder(true)
                .footerText("Immutable Audit Dossier • {{claimNumber}} • {{companyName}}")
                .blocksJson(blocks)
                .isActive(true)
                .build();
    }
}
