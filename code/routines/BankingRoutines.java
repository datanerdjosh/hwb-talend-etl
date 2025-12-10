// ============================================================================
// BankingRoutines.java
// Custom Talend Routine for Banking ETL Operations
// Project: BANKING_ETL
// Version: 1.4
// Author: data-engineering-team
// ============================================================================

package routines;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Banking-specific data transformation and validation routines.
 * Used across all banking ETL jobs for consistent data handling.
 */
public class BankingRoutines {

    // MCC Category Mapping
    private static final Map<String, String> MCC_CATEGORIES = new HashMap<>();
    static {
        // Airlines
        MCC_CATEGORIES.put("3000", "TRAVEL_AIRLINES");
        MCC_CATEGORIES.put("3001", "TRAVEL_AIRLINES");
        MCC_CATEGORIES.put("4511", "TRAVEL_AIRLINES");
        
        // Hotels
        MCC_CATEGORIES.put("3500", "TRAVEL_HOTELS");
        MCC_CATEGORIES.put("3501", "TRAVEL_HOTELS");
        MCC_CATEGORIES.put("7011", "TRAVEL_HOTELS");
        
        // Restaurants
        MCC_CATEGORIES.put("5812", "DINING_RESTAURANTS");
        MCC_CATEGORIES.put("5813", "DINING_BARS");
        MCC_CATEGORIES.put("5814", "DINING_FAST_FOOD");
        
        // Gas Stations
        MCC_CATEGORIES.put("5541", "AUTO_GAS_STATIONS");
        MCC_CATEGORIES.put("5542", "AUTO_GAS_STATIONS");
        
        // Grocery
        MCC_CATEGORIES.put("5411", "RETAIL_GROCERY");
        MCC_CATEGORIES.put("5422", "RETAIL_GROCERY");
        
        // Department Stores
        MCC_CATEGORIES.put("5311", "RETAIL_DEPARTMENT_STORES");
        MCC_CATEGORIES.put("5331", "RETAIL_VARIETY_STORES");
        
        // Electronics
        MCC_CATEGORIES.put("5732", "RETAIL_ELECTRONICS");
        MCC_CATEGORIES.put("5734", "RETAIL_COMPUTERS");
        
        // Healthcare
        MCC_CATEGORIES.put("5912", "HEALTHCARE_PHARMACY");
        MCC_CATEGORIES.put("8011", "HEALTHCARE_DOCTORS");
        MCC_CATEGORIES.put("8021", "HEALTHCARE_DENTISTS");
        MCC_CATEGORIES.put("8062", "HEALTHCARE_HOSPITALS");
        
        // Utilities
        MCC_CATEGORIES.put("4900", "UTILITIES_ELECTRIC");
        MCC_CATEGORIES.put("4814", "UTILITIES_TELECOM");
        MCC_CATEGORIES.put("4816", "UTILITIES_INTERNET");
        
        // Financial Services
        MCC_CATEGORIES.put("6010", "FINANCIAL_ATM");
        MCC_CATEGORIES.put("6011", "FINANCIAL_ATM");
        MCC_CATEGORIES.put("6012", "FINANCIAL_BANKS");
        
        // Government
        MCC_CATEGORIES.put("9211", "GOVERNMENT_COURTS");
        MCC_CATEGORIES.put("9222", "GOVERNMENT_FINES");
        MCC_CATEGORIES.put("9311", "GOVERNMENT_TAX");
        
        // High Risk MCCs (for fraud detection)
        MCC_CATEGORIES.put("5933", "HIGH_RISK_PAWN_SHOPS");
        MCC_CATEGORIES.put("5944", "HIGH_RISK_JEWELRY");
        MCC_CATEGORIES.put("7995", "HIGH_RISK_GAMBLING");
        MCC_CATEGORIES.put("5962", "HIGH_RISK_TELEMARKETING");
        MCC_CATEGORIES.put("7273", "HIGH_RISK_DATING_ESCORT");
    }
    
    // Balance Tier Thresholds
    private static final BigDecimal TIER_1_THRESHOLD = new BigDecimal("10000");
    private static final BigDecimal TIER_2_THRESHOLD = new BigDecimal("50000");
    private static final BigDecimal TIER_3_THRESHOLD = new BigDecimal("100000");
    private static final BigDecimal TIER_4_THRESHOLD = new BigDecimal("500000");
    private static final BigDecimal TIER_5_THRESHOLD = new BigDecimal("1000000");

    /**
     * Masks SSN for display/storage, showing only last 4 digits.
     * Input can be encrypted or plain SSN.
     * 
     * @param encryptedSSN The encrypted or plain SSN
     * @return Masked SSN in format XXX-XX-1234
     */
    public static String maskSSN(String encryptedSSN) {
        if (encryptedSSN == null || encryptedSSN.isEmpty()) {
            return null;
        }
        
        // If encrypted, decrypt first (simplified - in production use proper decryption)
        String ssn = encryptedSSN;
        if (encryptedSSN.startsWith("enc:")) {
            // Simulated decryption - replace with actual AES decryption
            ssn = decryptSSN(encryptedSSN);
        }
        
        // Remove any existing formatting
        String cleanSSN = ssn.replaceAll("[^0-9]", "");
        
        if (cleanSSN.length() < 4) {
            return "XXX-XX-XXXX";
        }
        
        String lastFour = cleanSSN.substring(cleanSSN.length() - 4);
        return "XXX-XX-" + lastFour;
    }
    
    /**
     * Decrypts SSN (placeholder - implement actual AES-256 decryption)
     */
    private static String decryptSSN(String encrypted) {
        // In production: Use javax.crypto for AES-256 decryption
        // This is a placeholder that returns masked value
        return "000000000";
    }

    /**
     * Formats address components into a standardized single-line address.
     * 
     * @param line1 Address line 1
     * @param line2 Address line 2 (optional)
     * @param city City
     * @param state State/Province
     * @param postalCode Postal/ZIP code
     * @param countryCode ISO country code
     * @return Formatted address string
     */
    public static String formatAddress(String line1, String line2, String city, 
                                        String state, String postalCode, String countryCode) {
        StringBuilder address = new StringBuilder();
        
        if (line1 != null && !line1.trim().isEmpty()) {
            address.append(standardizeAddressLine(line1.trim()));
        }
        
        if (line2 != null && !line2.trim().isEmpty()) {
            if (address.length() > 0) address.append(", ");
            address.append(line2.trim());
        }
        
        if (city != null && !city.trim().isEmpty()) {
            if (address.length() > 0) address.append(", ");
            address.append(city.trim());
        }
        
        if (state != null && !state.trim().isEmpty()) {
            if (address.length() > 0) address.append(", ");
            address.append(state.trim().toUpperCase());
        }
        
        if (postalCode != null && !postalCode.trim().isEmpty()) {
            if (address.length() > 0) address.append(" ");
            address.append(postalCode.trim());
        }
        
        if (countryCode != null && !countryCode.trim().isEmpty() && !"USA".equals(countryCode) && !"US".equals(countryCode)) {
            if (address.length() > 0) address.append(", ");
            address.append(countryCode.trim().toUpperCase());
        }
        
        return address.length() > 0 ? address.toString() : null;
    }
    
    /**
     * Standardizes address line (expands abbreviations, fixes casing)
     */
    private static String standardizeAddressLine(String line) {
        if (line == null) return null;
        
        String standardized = line.toUpperCase();
        
        // Common abbreviation expansions
        standardized = standardized.replaceAll("\\bST\\b", "STREET");
        standardized = standardized.replaceAll("\\bAVE\\b", "AVENUE");
        standardized = standardized.replaceAll("\\bBLVD\\b", "BOULEVARD");
        standardized = standardized.replaceAll("\\bDR\\b", "DRIVE");
        standardized = standardized.replaceAll("\\bLN\\b", "LANE");
        standardized = standardized.replaceAll("\\bCT\\b", "COURT");
        standardized = standardized.replaceAll("\\bRD\\b", "ROAD");
        standardized = standardized.replaceAll("\\bAPT\\b", "APARTMENT");
        standardized = standardized.replaceAll("\\bSTE\\b", "SUITE");
        standardized = standardized.replaceAll("\\bFL\\b", "FLOOR");
        
        // Convert to title case
        return toTitleCase(standardized);
    }
    
    /**
     * Converts string to title case
     */
    private static String toTitleCase(String input) {
        if (input == null || input.isEmpty()) return input;
        
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;
        
        for (char c : input.toLowerCase().toCharArray()) {
            if (Character.isWhitespace(c) || c == '-' || c == '\'') {
                capitalizeNext = true;
                result.append(c);
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(c);
            }
        }
        
        return result.toString();
    }

    /**
     * Categorizes transaction based on type and MCC code.
     * 
     * @param transactionType The transaction type code
     * @param mcc Merchant Category Code
     * @return Transaction category
     */
    public static String categorizeTransaction(String transactionType, String mcc) {
        if (transactionType == null) {
            return "UNKNOWN";
        }
        
        // First check transaction type
        String type = transactionType.toUpperCase();
        
        if (type.contains("CASH") || type.equals("ATM")) {
            return "CASH";
        }
        if (type.contains("WIRE") || type.contains("TRANSFER")) {
            return "TRANSFER";
        }
        if (type.contains("ACH")) {
            return "ACH";
        }
        if (type.contains("CHECK") || type.contains("CHEQUE")) {
            return "CHECK";
        }
        if (type.contains("FEE") || type.contains("CHARGE")) {
            return "FEE";
        }
        if (type.contains("INTEREST")) {
            return "INTEREST";
        }
        if (type.contains("DEPOSIT")) {
            return "DEPOSIT";
        }
        
        // If POS/Card transaction, use MCC
        if (type.contains("POS") || type.contains("CARD") || type.contains("PURCHASE")) {
            if (mcc != null && MCC_CATEGORIES.containsKey(mcc)) {
                return MCC_CATEGORIES.get(mcc);
            }
            return "CARD_PURCHASE";
        }
        
        return "OTHER";
    }

    /**
     * Gets the category for a Merchant Category Code.
     * 
     * @param mcc Merchant Category Code
     * @return Category name or "UNCATEGORIZED"
     */
    public static String getMCCCategory(String mcc) {
        if (mcc == null || mcc.isEmpty()) {
            return "UNCATEGORIZED";
        }
        
        String category = MCC_CATEGORIES.get(mcc);
        if (category != null) {
            return category;
        }
        
        // Try to categorize by MCC range
        try {
            int mccNum = Integer.parseInt(mcc);
            
            if (mccNum >= 3000 && mccNum <= 3999) return "TRAVEL_AIRLINES";
            if (mccNum >= 4000 && mccNum <= 4799) return "TRANSPORTATION";
            if (mccNum >= 4800 && mccNum <= 4999) return "UTILITIES";
            if (mccNum >= 5000 && mccNum <= 5599) return "RETAIL";
            if (mccNum >= 5600 && mccNum <= 5699) return "CLOTHING";
            if (mccNum >= 5700 && mccNum <= 5999) return "MISCELLANEOUS_STORES";
            if (mccNum >= 6000 && mccNum <= 6999) return "FINANCIAL_SERVICES";
            if (mccNum >= 7000 && mccNum <= 7999) return "BUSINESS_SERVICES";
            if (mccNum >= 8000 && mccNum <= 8999) return "PROFESSIONAL_SERVICES";
            if (mccNum >= 9000 && mccNum <= 9999) return "GOVERNMENT";
            
        } catch (NumberFormatException e) {
            // Invalid MCC format
        }
        
        return "UNCATEGORIZED";
    }

    /**
     * Determines balance tier for segmentation and reporting.
     * 
     * @param balance Account balance
     * @return Tier name (TIER_1 through TIER_6)
     */
    public static String getBalanceTier(BigDecimal balance) {
        if (balance == null || balance.compareTo(BigDecimal.ZERO) <= 0) {
            return "TIER_0_ZERO_OR_NEGATIVE";
        }
        
        if (balance.compareTo(TIER_1_THRESHOLD) < 0) {
            return "TIER_1_UNDER_10K";
        }
        if (balance.compareTo(TIER_2_THRESHOLD) < 0) {
            return "TIER_2_10K_TO_50K";
        }
        if (balance.compareTo(TIER_3_THRESHOLD) < 0) {
            return "TIER_3_50K_TO_100K";
        }
        if (balance.compareTo(TIER_4_THRESHOLD) < 0) {
            return "TIER_4_100K_TO_500K";
        }
        if (balance.compareTo(TIER_5_THRESHOLD) < 0) {
            return "TIER_5_500K_TO_1M";
        }
        
        return "TIER_6_OVER_1M";
    }

    /**
     * Validates account number format based on account type.
     * 
     * @param accountNumber The account number to validate
     * @param accountType Account type (CHECKING, SAVINGS, etc.)
     * @return true if valid
     */
    public static boolean validateAccountNumber(String accountNumber, String accountType) {
        if (accountNumber == null || accountNumber.isEmpty()) {
            return false;
        }
        
        // Remove spaces and dashes
        String clean = accountNumber.replaceAll("[\\s-]", "");
        
        // Check length (typically 10-12 digits for US bank accounts)
        if (clean.length() < 8 || clean.length() > 17) {
            return false;
        }
        
        // Must be numeric
        if (!clean.matches("\\d+")) {
            return false;
        }
        
        // Optional: Validate check digit using Luhn algorithm
        return validateLuhn(clean);
    }
    
    /**
     * Luhn algorithm for account number validation
     */
    private static boolean validateLuhn(String number) {
        int sum = 0;
        boolean alternate = false;
        
        for (int i = number.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(number.substring(i, i + 1));
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n = (n % 10) + 1;
                }
            }
            sum += n;
            alternate = !alternate;
        }
        
        return (sum % 10 == 0);
    }

    /**
     * Calculates customer age from date of birth.
     * 
     * @param dateOfBirth Date of birth
     * @param asOfDate Date to calculate age as of
     * @return Age in years
     */
    public static Integer calculateAge(java.util.Date dateOfBirth, java.util.Date asOfDate) {
        if (dateOfBirth == null || asOfDate == null) {
            return null;
        }
        
        java.util.Calendar dob = java.util.Calendar.getInstance();
        dob.setTime(dateOfBirth);
        
        java.util.Calendar asOf = java.util.Calendar.getInstance();
        asOf.setTime(asOfDate);
        
        int age = asOf.get(java.util.Calendar.YEAR) - dob.get(java.util.Calendar.YEAR);
        
        // Adjust if birthday hasn't occurred yet this year
        if (asOf.get(java.util.Calendar.DAY_OF_YEAR) < dob.get(java.util.Calendar.DAY_OF_YEAR)) {
            age--;
        }
        
        return age;
    }

    /**
     * Determines if a transaction is potentially structuring (breaking up 
     * transactions to avoid CTR reporting threshold).
     * 
     * @param amount Transaction amount
     * @param dailyTotal Running daily total for customer
     * @param transactionCount Number of transactions today
     * @return true if structuring indicators present
     */
    public static boolean checkStructuringIndicators(BigDecimal amount, 
                                                      BigDecimal dailyTotal, 
                                                      int transactionCount) {
        BigDecimal ctrThreshold = new BigDecimal("10000");
        BigDecimal structuringIndicator = new BigDecimal("9000");
        
        // Single transaction just under threshold
        if (amount.compareTo(structuringIndicator) >= 0 && 
            amount.compareTo(ctrThreshold) < 0) {
            return true;
        }
        
        // Multiple transactions that sum to near threshold
        if (transactionCount >= 3 && 
            dailyTotal.compareTo(structuringIndicator) >= 0 && 
            dailyTotal.compareTo(ctrThreshold) < 0) {
            return true;
        }
        
        // Multiple transactions in $2000-$3000 range
        BigDecimal lowerBound = new BigDecimal("2000");
        BigDecimal upperBound = new BigDecimal("3500");
        if (transactionCount >= 4 && 
            amount.compareTo(lowerBound) >= 0 && 
            amount.compareTo(upperBound) <= 0) {
            return true;
        }
        
        return false;
    }

    /**
     * Formats phone number to E.164 international standard.
     * 
     * @param phoneNumber Raw phone number
     * @param countryCode ISO country code
     * @return Formatted phone number or null if invalid
     */
    public static String formatPhoneE164(String phoneNumber, String countryCode) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            return null;
        }
        
        // Remove all non-numeric characters
        String digits = phoneNumber.replaceAll("[^0-9]", "");
        
        // Handle US numbers
        if (countryCode == null || "US".equals(countryCode) || "USA".equals(countryCode)) {
            if (digits.length() == 10) {
                return "+1" + digits;
            }
            if (digits.length() == 11 && digits.startsWith("1")) {
                return "+" + digits;
            }
        }
        
        // For other countries, assume the digits are complete with country code
        if (digits.length() >= 10 && digits.length() <= 15) {
            return "+" + digits;
        }
        
        return null; // Invalid format
    }

    /**
     * Masks account number for display, showing only last 4 digits.
     * 
     * @param accountNumber Full account number
     * @return Masked account number
     */
    public static String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() < 4) {
            return "****";
        }
        
        int visibleDigits = 4;
        int maskLength = accountNumber.length() - visibleDigits;
        
        StringBuilder masked = new StringBuilder();
        for (int i = 0; i < maskLength; i++) {
            masked.append("*");
        }
        masked.append(accountNumber.substring(maskLength));
        
        return masked.toString();
    }
}
