// ============================================================================
// InterestRoutines.java
// Custom Talend Routine for Interest Calculation Operations
// Project: BANKING_ETL
// Version: 2.1
// Author: treasury-operations
// ============================================================================

package routines;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Calendar;
import java.util.Date;

/**
 * Interest calculation routines supporting multiple day count conventions,
 * compounding methods, and rate structures used in banking.
 */
public class InterestRoutines {

    // Precision for intermediate calculations
    private static final MathContext CALC_PRECISION = new MathContext(20, RoundingMode.HALF_UP);
    
    // Common day count convention constants
    public static final String ACTUAL_365 = "ACTUAL_365";
    public static final String ACTUAL_360 = "ACTUAL_360";
    public static final String THIRTY_360 = "30_360";
    public static final String ACTUAL_ACTUAL = "ACTUAL_ACTUAL";
    
    // Days in year for each convention
    private static final BigDecimal DAYS_365 = new BigDecimal("365");
    private static final BigDecimal DAYS_360 = new BigDecimal("360");
    private static final BigDecimal DAYS_366 = new BigDecimal("366");

    /**
     * Calculates daily interest accrual for a given balance and annual rate.
     * 
     * @param balance The principal balance
     * @param annualRatePercent Annual interest rate as percentage (e.g., 5.25 for 5.25%)
     * @param dayCountConvention Day count convention (ACTUAL_365, ACTUAL_360, 30_360)
     * @return Daily interest amount
     */
    public static BigDecimal calculateDailyInterest(BigDecimal balance, 
                                                     BigDecimal annualRatePercent, 
                                                     String dayCountConvention) {
        if (balance == null || annualRatePercent == null || 
            balance.compareTo(BigDecimal.ZERO) <= 0 || 
            annualRatePercent.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        
        // Convert percentage to decimal (5.25% -> 0.0525)
        BigDecimal annualRateDecimal = annualRatePercent.divide(
            new BigDecimal("100"), CALC_PRECISION);
        
        // Get days in year based on convention
        BigDecimal daysInYear = getDaysInYear(dayCountConvention, new Date());
        
        // Daily interest = Principal × (Annual Rate / Days in Year)
        BigDecimal dailyRate = annualRateDecimal.divide(daysInYear, CALC_PRECISION);
        BigDecimal dailyInterest = balance.multiply(dailyRate, CALC_PRECISION);
        
        return dailyInterest;
    }

    /**
     * Calculates interest for a period between two dates.
     * 
     * @param balance Principal balance
     * @param annualRatePercent Annual interest rate as percentage
     * @param startDate Period start date
     * @param endDate Period end date
     * @param dayCountConvention Day count convention
     * @return Interest for the period
     */
    public static BigDecimal calculatePeriodInterest(BigDecimal balance,
                                                      BigDecimal annualRatePercent,
                                                      Date startDate,
                                                      Date endDate,
                                                      String dayCountConvention) {
        if (balance == null || annualRatePercent == null || 
            startDate == null || endDate == null) {
            return BigDecimal.ZERO;
        }
        
        if (endDate.before(startDate)) {
            return BigDecimal.ZERO;
        }
        
        // Convert percentage to decimal
        BigDecimal annualRateDecimal = annualRatePercent.divide(
            new BigDecimal("100"), CALC_PRECISION);
        
        // Calculate day count fraction based on convention
        BigDecimal dayCountFraction = calculateDayCountFraction(
            startDate, endDate, dayCountConvention);
        
        // Interest = Principal × Rate × Day Count Fraction
        BigDecimal interest = balance.multiply(annualRateDecimal, CALC_PRECISION)
                                     .multiply(dayCountFraction, CALC_PRECISION);
        
        return interest;
    }

    /**
     * Calculates compound interest for a period.
     * 
     * @param principal Initial principal
     * @param annualRatePercent Annual interest rate as percentage
     * @param compoundingFrequency Number of times interest compounds per year
     * @param years Number of years
     * @return Final amount (principal + compound interest)
     */
    public static BigDecimal calculateCompoundInterest(BigDecimal principal,
                                                        BigDecimal annualRatePercent,
                                                        int compoundingFrequency,
                                                        BigDecimal years) {
        if (principal == null || annualRatePercent == null || 
            compoundingFrequency <= 0 || years == null) {
            return principal;
        }
        
        // Convert percentage to decimal
        BigDecimal rate = annualRatePercent.divide(new BigDecimal("100"), CALC_PRECISION);
        
        // A = P(1 + r/n)^(nt)
        BigDecimal n = new BigDecimal(compoundingFrequency);
        BigDecimal ratePerPeriod = rate.divide(n, CALC_PRECISION);
        BigDecimal onePlusRate = BigDecimal.ONE.add(ratePerPeriod);
        BigDecimal exponent = n.multiply(years);
        
        // Use logarithms for large exponents
        double base = onePlusRate.doubleValue();
        double exp = exponent.doubleValue();
        double compoundFactor = Math.pow(base, exp);
        
        BigDecimal finalAmount = principal.multiply(
            new BigDecimal(compoundFactor), CALC_PRECISION);
        
        return finalAmount;
    }

    /**
     * Calculates tiered interest based on balance brackets.
     * 
     * @param balance Account balance
     * @param tier1Rate Rate for tier 1 (as percentage)
     * @param tier1Threshold Upper limit for tier 1
     * @param tier2Rate Rate for tier 2 (as percentage)
     * @param tier2Threshold Upper limit for tier 2
     * @param tier3Rate Rate for tier 3 (as percentage)
     * @param dayCountConvention Day count convention
     * @return Total daily interest across all tiers
     */
    public static BigDecimal calculateTieredDailyInterest(BigDecimal balance,
                                                           BigDecimal tier1Rate,
                                                           BigDecimal tier1Threshold,
                                                           BigDecimal tier2Rate,
                                                           BigDecimal tier2Threshold,
                                                           BigDecimal tier3Rate,
                                                           String dayCountConvention) {
        if (balance == null || balance.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal totalInterest = BigDecimal.ZERO;
        BigDecimal remainingBalance = balance;
        
        // Tier 1: 0 to tier1Threshold
        if (tier1Rate != null && tier1Threshold != null) {
            BigDecimal tier1Balance = remainingBalance.min(tier1Threshold);
            if (tier1Balance.compareTo(BigDecimal.ZERO) > 0) {
                totalInterest = totalInterest.add(
                    calculateDailyInterest(tier1Balance, tier1Rate, dayCountConvention));
                remainingBalance = remainingBalance.subtract(tier1Balance);
            }
        }
        
        // Tier 2: tier1Threshold to tier2Threshold
        if (tier2Rate != null && tier2Threshold != null && 
            remainingBalance.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal tier2Limit = tier2Threshold.subtract(
                tier1Threshold != null ? tier1Threshold : BigDecimal.ZERO);
            BigDecimal tier2Balance = remainingBalance.min(tier2Limit);
            if (tier2Balance.compareTo(BigDecimal.ZERO) > 0) {
                totalInterest = totalInterest.add(
                    calculateDailyInterest(tier2Balance, tier2Rate, dayCountConvention));
                remainingBalance = remainingBalance.subtract(tier2Balance);
            }
        }
        
        // Tier 3: Above tier2Threshold
        if (tier3Rate != null && remainingBalance.compareTo(BigDecimal.ZERO) > 0) {
            totalInterest = totalInterest.add(
                calculateDailyInterest(remainingBalance, tier3Rate, dayCountConvention));
        }
        
        return totalInterest;
    }

    /**
     * Calculates the Annual Percentage Yield (APY) from a nominal rate.
     * 
     * @param nominalRatePercent Nominal annual rate as percentage
     * @param compoundingFrequency Number of compounding periods per year
     * @return APY as percentage
     */
    public static BigDecimal calculateAPY(BigDecimal nominalRatePercent, 
                                          int compoundingFrequency) {
        if (nominalRatePercent == null || compoundingFrequency <= 0) {
            return BigDecimal.ZERO;
        }
        
        // APY = (1 + r/n)^n - 1
        BigDecimal rate = nominalRatePercent.divide(new BigDecimal("100"), CALC_PRECISION);
        BigDecimal n = new BigDecimal(compoundingFrequency);
        BigDecimal ratePerPeriod = rate.divide(n, CALC_PRECISION);
        
        double base = BigDecimal.ONE.add(ratePerPeriod).doubleValue();
        double apy = Math.pow(base, compoundingFrequency) - 1;
        
        // Convert back to percentage
        return new BigDecimal(apy * 100).setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Calculates variable rate based on index and spread.
     * 
     * @param indexRate Current index rate (Fed Funds, SOFR, Prime, etc.)
     * @param spread Rate spread/margin
     * @param floor Minimum rate floor
     * @param ceiling Maximum rate ceiling
     * @return Calculated variable rate
     */
    public static BigDecimal calculateVariableRate(BigDecimal indexRate,
                                                    BigDecimal spread,
                                                    BigDecimal floor,
                                                    BigDecimal ceiling) {
        if (indexRate == null) {
            return floor != null ? floor : BigDecimal.ZERO;
        }
        
        BigDecimal rate = indexRate;
        
        // Add spread
        if (spread != null) {
            rate = rate.add(spread);
        }
        
        // Apply floor
        if (floor != null && rate.compareTo(floor) < 0) {
            rate = floor;
        }
        
        // Apply ceiling
        if (ceiling != null && rate.compareTo(ceiling) > 0) {
            rate = ceiling;
        }
        
        return rate.setScale(5, RoundingMode.HALF_UP);
    }

    /**
     * Gets the number of days in a year based on day count convention.
     */
    private static BigDecimal getDaysInYear(String convention, Date date) {
        if (convention == null) {
            convention = ACTUAL_365;
        }
        
        switch (convention) {
            case ACTUAL_360:
            case THIRTY_360:
                return DAYS_360;
            case ACTUAL_ACTUAL:
                // Check if leap year
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);
                int year = cal.get(Calendar.YEAR);
                if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) {
                    return DAYS_366;
                }
                return DAYS_365;
            case ACTUAL_365:
            default:
                return DAYS_365;
        }
    }

    /**
     * Calculates day count fraction between two dates based on convention.
     */
    private static BigDecimal calculateDayCountFraction(Date startDate, 
                                                         Date endDate, 
                                                         String convention) {
        if (convention == null) {
            convention = ACTUAL_365;
        }
        
        Calendar startCal = Calendar.getInstance();
        startCal.setTime(startDate);
        
        Calendar endCal = Calendar.getInstance();
        endCal.setTime(endDate);
        
        int actualDays;
        BigDecimal daysInYear;
        
        switch (convention) {
            case THIRTY_360:
                // 30/360 convention
                int d1 = Math.min(startCal.get(Calendar.DAY_OF_MONTH), 30);
                int d2 = startCal.get(Calendar.DAY_OF_MONTH) == 31 ? 
                    Math.min(endCal.get(Calendar.DAY_OF_MONTH), 30) : 
                    endCal.get(Calendar.DAY_OF_MONTH);
                int m1 = startCal.get(Calendar.MONTH);
                int m2 = endCal.get(Calendar.MONTH);
                int y1 = startCal.get(Calendar.YEAR);
                int y2 = endCal.get(Calendar.YEAR);
                
                actualDays = (y2 - y1) * 360 + (m2 - m1) * 30 + (d2 - d1);
                daysInYear = DAYS_360;
                break;
                
            case ACTUAL_360:
                long diffMillis = endDate.getTime() - startDate.getTime();
                actualDays = (int) (diffMillis / (1000 * 60 * 60 * 24));
                daysInYear = DAYS_360;
                break;
                
            case ACTUAL_ACTUAL:
            case ACTUAL_365:
            default:
                long diffMs = endDate.getTime() - startDate.getTime();
                actualDays = (int) (diffMs / (1000 * 60 * 60 * 24));
                daysInYear = getDaysInYear(convention, startDate);
                break;
        }
        
        return new BigDecimal(actualDays).divide(daysInYear, CALC_PRECISION);
    }

    /**
     * Calculates the effective annual rate for continuous compounding.
     * 
     * @param nominalRatePercent Nominal rate as percentage
     * @return Effective annual rate as percentage
     */
    public static BigDecimal calculateContinuousCompoundingRate(BigDecimal nominalRatePercent) {
        if (nominalRatePercent == null) {
            return BigDecimal.ZERO;
        }
        
        double rate = nominalRatePercent.doubleValue() / 100.0;
        double effectiveRate = Math.exp(rate) - 1;
        
        return new BigDecimal(effectiveRate * 100).setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Determines if interest should be paid based on cycle and last payment date.
     * 
     * @param paymentFrequency MONTHLY, QUARTERLY, SEMI_ANNUAL, ANNUAL
     * @param lastPaymentDate Last interest payment date
     * @param currentDate Current processing date
     * @return true if interest payment is due
     */
    public static boolean isInterestPaymentDue(String paymentFrequency,
                                                Date lastPaymentDate,
                                                Date currentDate) {
        if (paymentFrequency == null || lastPaymentDate == null || currentDate == null) {
            return false;
        }
        
        Calendar lastPay = Calendar.getInstance();
        lastPay.setTime(lastPaymentDate);
        
        Calendar current = Calendar.getInstance();
        current.setTime(currentDate);
        
        int monthsSinceLastPayment = 
            (current.get(Calendar.YEAR) - lastPay.get(Calendar.YEAR)) * 12 +
            (current.get(Calendar.MONTH) - lastPay.get(Calendar.MONTH));
        
        switch (paymentFrequency.toUpperCase()) {
            case "MONTHLY":
                return monthsSinceLastPayment >= 1;
            case "QUARTERLY":
                return monthsSinceLastPayment >= 3;
            case "SEMI_ANNUAL":
            case "SEMIANNUAL":
                return monthsSinceLastPayment >= 6;
            case "ANNUAL":
            case "YEARLY":
                return monthsSinceLastPayment >= 12;
            default:
                return false;
        }
    }
}
