// ============================================================================
// RegulatoryRoutines.java
// Custom Talend Routine for Regulatory Compliance Operations
// Project: BANKING_ETL
// Version: 1.6
// Author: compliance-team
// ============================================================================

package routines;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Regulatory compliance routines for BSA/AML, FATCA, CRS, and FinCEN reporting.
 * Implements requirements per 31 CFR 1010 and 31 CFR 1020.
 */
public class RegulatoryRoutines {

    // SAR Activity Type Codes (FinCEN Form 111)
    private static final Map<String, String> SAR_ACTIVITY_CODES = new HashMap<>();
    static {
        SAR_ACTIVITY_CODES.put("FRAUD", "35");
        SAR_ACTIVITY_CODES.put("STRUCTURING", "30");
        SAR_ACTIVITY_CODES.put("MONEY_LAUNDERING", "29");
        SAR_ACTIVITY_CODES.put("TERRORIST_FINANCING", "37");
        SAR_ACTIVITY_CODES.put("IDENTITY_THEFT", "17");
        SAR_ACTIVITY_CODES.put("CHECK_FRAUD", "8");
        SAR_ACTIVITY_CODES.put("WIRE_FRAUD", "14");
        SAR_ACTIVITY_CODES.put("LOAN_FRAUD", "21");
        SAR_ACTIVITY_CODES.put("CREDIT_CARD_FRAUD", "10");
        SAR_ACTIVITY_CODES.put("COMPUTER_INTRUSION", "9");
        SAR_ACTIVITY_CODES.put("EMBEZZLEMENT", "13");
        SAR_ACTIVITY_CODES.put("BRIBERY", "6");
        SAR_ACTIVITY_CODES.put("COUNTERFEIT_CHECK", "11");
        SAR_ACTIVITY_CODES.put("SUSPICIOUS_CASH", "36");
        SAR_ACTIVITY_CODES.put("UNKNOWN", "99");
    }

    // High-risk country codes (FATF grey/black list - simplified)
    private static final String[] HIGH_RISK_COUNTRIES = {
        "IRN", "PRK", "MMR", "SYR", "YEM", "AFG", 
        "ALB", "BRB", "BFA", "CMR", "CAY", "HTI",
        "JAM", "JOR", "MLI", "MAR", "MOZ", "NGA",
        "PAK", "PAN", "PHL", "SEN", "ZAF", "TZA",
        "TUR", "UGA", "ARE", "VNM"
    };

    /**
     * Maps internal alert type to FinCEN SAR activity category code.
     * 
     * @param alertType Internal alert type
     * @return FinCEN activity code
     */
    public static String mapAlertTypeToSARCategory(String alertType) {
        if (alertType == null || alertType.isEmpty()) {
            return "99"; // Unknown/Other
        }
        
        String normalizedType = alertType.toUpperCase().replace(" ", "_");
        
        // Direct mapping
        if (SAR_ACTIVITY_CODES.containsKey(normalizedType)) {
            return SAR_ACTIVITY_CODES.get(normalizedType);
        }
        
        // Pattern matching for common variations
        if (normalizedType.contains("FRAUD")) {
            if (normalizedType.contains("CHECK")) return "8";
            if (normalizedType.contains("WIRE")) return "14";
            if (normalizedType.contains("LOAN")) return "21";
            if (normalizedType.contains("CARD") || normalizedType.contains("CREDIT")) return "10";
            return "35"; // General fraud
        }
        
        if (normalizedType.contains("STRUCTURE") || normalizedType.contains("SMURFING")) {
            return "30"; // Structuring
        }
        
        if (normalizedType.contains("LAUNDER") || normalizedType.contains("AML")) {
            return "29"; // Money laundering
        }
        
        if (normalizedType.contains("TERROR") || normalizedType.contains("TF")) {
            return "37"; // Terrorist financing
        }
        
        if (normalizedType.contains("IDENTITY") || normalizedType.contains("ID_THEFT")) {
            return "17"; // Identity theft
        }
        
        if (normalizedType.contains("VELOCITY") || normalizedType.contains("UNUSUAL")) {
            return "36"; // Suspicious cash activity
        }
        
        return "99"; // Unknown/Other
    }

    /**
     * Generates SAR narrative text from alert details.
     * Follows FinCEN guidelines for clear, complete narrative.
     * 
     * @param alertType Type of suspicious activity
     * @param alertReason Detailed reason for alert
     * @param fraudScore ML model fraud score
     * @param totalAmount Total amount involved
     * @param transactionIds Comma-separated transaction IDs
     * @return Formatted SAR narrative
     */
    public static String generateSARNarrative(String alertType,
                                               String alertReason,
                                               BigDecimal fraudScore,
                                               BigDecimal totalAmount,
                                               String transactionIds) {
        StringBuilder narrative = new StringBuilder();
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMMM dd, yyyy");
        
        // Opening statement (Who, What)
        narrative.append("This Suspicious Activity Report is being filed to report ");
        narrative.append(getSuspiciousActivityDescription(alertType));
        narrative.append(". ");
        
        // Amount involved (How much)
        if (totalAmount != null && totalAmount.compareTo(BigDecimal.ZERO) > 0) {
            narrative.append("The total amount involved in this activity is approximately $");
            narrative.append(String.format("%,.2f", totalAmount.doubleValue()));
            narrative.append(". ");
        }
        
        // Detection method (How detected)
        narrative.append("\n\nDETECTION METHOD: ");
        narrative.append("The suspicious activity was identified through the institution's ");
        narrative.append("automated transaction monitoring system");
        if (fraudScore != null) {
            narrative.append(", which assigned a risk score of ");
            narrative.append(String.format("%.2f", fraudScore.doubleValue() * 100));
            narrative.append(" out of 100");
        }
        narrative.append(". ");
        
        // Alert reason details
        if (alertReason != null && !alertReason.isEmpty()) {
            narrative.append("\n\nINDICATORS OBSERVED: ");
            narrative.append(alertReason);
            narrative.append(" ");
        }
        
        // Transaction reference
        if (transactionIds != null && !transactionIds.isEmpty()) {
            String[] ids = transactionIds.split(",");
            narrative.append("\n\nRELATED TRANSACTIONS: ");
            narrative.append("This filing references ");
            narrative.append(ids.length);
            narrative.append(" transaction(s). Internal reference numbers: ");
            
            // Limit to first 10 for readability
            int displayCount = Math.min(ids.length, 10);
            for (int i = 0; i < displayCount; i++) {
                if (i > 0) narrative.append(", ");
                narrative.append(ids[i].trim());
            }
            if (ids.length > 10) {
                narrative.append(", and ");
                narrative.append(ids.length - 10);
                narrative.append(" additional transactions");
            }
            narrative.append(". ");
        }
        
        // Closing statement
        narrative.append("\n\nACTION TAKEN: ");
        narrative.append("The institution has reviewed this activity and is filing this SAR ");
        narrative.append("in accordance with regulatory requirements. ");
        narrative.append("Account monitoring has been enhanced for the subject(s) involved.");
        
        return narrative.toString();
    }

    /**
     * Gets human-readable description for suspicious activity type.
     */
    private static String getSuspiciousActivityDescription(String alertType) {
        if (alertType == null) return "suspicious financial activity";
        
        String type = alertType.toUpperCase();
        
        if (type.contains("STRUCTUR")) {
            return "suspected structuring of cash transactions to evade reporting requirements";
        }
        if (type.contains("MONEY_LAUNDER") || type.contains("AML")) {
            return "suspected money laundering activity";
        }
        if (type.contains("FRAUD")) {
            return "suspected fraudulent activity";
        }
        if (type.contains("TERROR")) {
            return "suspicious activity potentially related to terrorist financing";
        }
        if (type.contains("IDENTITY")) {
            return "suspected identity theft or account takeover";
        }
        if (type.contains("VELOCITY") || type.contains("UNUSUAL")) {
            return "unusual transaction patterns inconsistent with expected customer behavior";
        }
        
        return "suspicious financial activity requiring further review";
    }

    /**
     * Masks account number for regulatory reports (shows last 4 only).
     * 
     * @param accountId Full account identifier
     * @return Masked account number for filing
     */
    public static String maskAccountNumber(String accountId) {
        if (accountId == null || accountId.length() < 4) {
            return "XXXX";
        }
        
        // Show last 4 characters only
        int length = accountId.length();
        StringBuilder masked = new StringBuilder();
        
        for (int i = 0; i < length - 4; i++) {
            masked.append("X");
        }
        masked.append(accountId.substring(length - 4));
        
        return masked.toString();
    }

    /**
     * Determines if a country is on high-risk watchlist.
     * 
     * @param countryCode ISO 3166-1 alpha-3 country code
     * @return true if high-risk country
     */
    public static boolean isHighRiskCountry(String countryCode) {
        if (countryCode == null || countryCode.isEmpty()) {
            return false;
        }
        
        String code = countryCode.toUpperCase().trim();
        
        for (String highRisk : HIGH_RISK_COUNTRIES) {
            if (highRisk.equals(code)) {
                return true;
            }
        }
        
        return false;
    }

    /**
     * Calculates total for CTR filing based on aggregated cash transactions.
     * Applies 24-hour aggregation rule per 31 CFR 1010.313.
     * 
     * @param cashIn Total cash received
     * @param cashOut Total cash paid out
     * @return true if CTR threshold exceeded
     */
    public static boolean exceedsCTRThreshold(BigDecimal cashIn, BigDecimal cashOut) {
        BigDecimal threshold = new BigDecimal("10000.00");
        
        if (cashIn != null && cashIn.compareTo(threshold) > 0) {
            return true;
        }
        
        if (cashOut != null && cashOut.compareTo(threshold) > 0) {
            return true;
        }
        
        return false;
    }

    /**
     * Validates TIN (Tax Identification Number) format.
     * Supports SSN, EIN, and ITIN formats.
     * 
     * @param tin Tax identification number
     * @param tinType Type: SSN, EIN, ITIN
     * @return true if valid format
     */
    public static boolean validateTIN(String tin, String tinType) {
        if (tin == null || tin.isEmpty()) {
            return false;
        }
        
        // Remove formatting
        String cleanTIN = tin.replaceAll("[^0-9]", "");
        
        if (tinType == null) {
            tinType = "SSN";
        }
        
        switch (tinType.toUpperCase()) {
            case "SSN":
                // SSN: 9 digits, not all zeros, not 000-XX-XXXX, not XXX-00-XXXX, not XXX-XX-0000
                if (cleanTIN.length() != 9) return false;
                if (cleanTIN.equals("000000000")) return false;
                if (cleanTIN.startsWith("000")) return false;
                if (cleanTIN.substring(3, 5).equals("00")) return false;
                if (cleanTIN.endsWith("0000")) return false;
                // SSN area numbers 900-999 reserved for ITIN
                int area = Integer.parseInt(cleanTIN.substring(0, 3));
                if (area >= 900 && area <= 999) return false;
                return true;
                
            case "EIN":
                // EIN: 9 digits, valid prefix
                if (cleanTIN.length() != 9) return false;
                int prefix = Integer.parseInt(cleanTIN.substring(0, 2));
                // Valid EIN prefixes
                return (prefix >= 10 && prefix <= 99);
                
            case "ITIN":
                // ITIN: 9 digits, starts with 9, 4th-5th digits 70-88, 90-92, 94-99
                if (cleanTIN.length() != 9) return false;
                if (!cleanTIN.startsWith("9")) return false;
                int group = Integer.parseInt(cleanTIN.substring(3, 5));
                return (group >= 70 && group <= 88) || 
                       (group >= 90 && group <= 92) || 
                       (group >= 94 && group <= 99);
                
            default:
                return cleanTIN.length() == 9;
        }
    }

    /**
     * Determines FATCA status based on US person indicators.
     * 
     * @param citizenshipCountry Country of citizenship
     * @param residenceCountry Country of residence
     * @param usPhoneIndicator Has US phone number
     * @param usAddressIndicator Has US address
     * @param birthCountry Country of birth
     * @return FATCA status code
     */
    public static String determineFATCAStatus(String citizenshipCountry,
                                               String residenceCountry,
                                               boolean usPhoneIndicator,
                                               boolean usAddressIndicator,
                                               String birthCountry) {
        // Clear US Person
        if ("USA".equals(citizenshipCountry) || "US".equals(citizenshipCountry)) {
            return "US_PERSON_CITIZEN";
        }
        
        if ("USA".equals(residenceCountry) || "US".equals(residenceCountry)) {
            return "US_PERSON_RESIDENT";
        }
        
        // US Indicia present - requires W-8BEN certification
        if (usPhoneIndicator || usAddressIndicator) {
            return "US_INDICIA_PRESENT";
        }
        
        if ("USA".equals(birthCountry) || "US".equals(birthCountry)) {
            return "US_INDICIA_BIRTH";
        }
        
        // Non-US Person with documentation
        return "NON_US_PERSON";
    }

    /**
     * Formats date for FinCEN filing (YYYYMMDD format).
     * 
     * @param date Date to format
     * @return Formatted date string
     */
    public static String formatFinCENDate(Date date) {
        if (date == null) {
            return "";
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
        return format.format(date);
    }

    /**
     * Generates unique filing reference number.
     * Format: INST-TYPE-YYYYMMDD-NNNNNN
     * 
     * @param institutionCode Bank institution code
     * @param filingType CTR or SAR
     * @param filingDate Filing date
     * @param sequenceNumber Daily sequence number
     * @return Filing reference number
     */
    public static String generateFilingReference(String institutionCode,
                                                  String filingType,
                                                  Date filingDate,
                                                  int sequenceNumber) {
        StringBuilder ref = new StringBuilder();
        
        ref.append(institutionCode != null ? institutionCode : "BANK");
        ref.append("-");
        ref.append(filingType != null ? filingType : "UNK");
        ref.append("-");
        ref.append(formatFinCENDate(filingDate));
        ref.append("-");
        ref.append(String.format("%06d", sequenceNumber));
        
        return ref.toString();
    }
}
