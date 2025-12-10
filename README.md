# Banking ETL Project - Talend Data Integration

## Project Overview

Enterprise-grade ETL pipeline for banking data integration, processing customer onboarding, transactions, fraud detection, regulatory reporting, and financial calculations.

**Project Code:** BANKING_ETL  
**Talend Version:** 8.0.1  
**Status:** Production  
**Team:** Data Engineering

---

## 📁 Project Structure

```
BANKING_ETL/
├── .project                          # Eclipse project configuration
├── talend.project                    # Talend project definition
├── process/                          # ETL Job definitions (.item files)
│   ├── JOB_CustomerOnboarding_0.1.item
│   ├── JOB_TransactionProcessing_0.1.item
│   ├── JOB_FraudDetectionScoring_0.1.item
│   ├── JOB_RegulatoryReporting_0.1.item
│   ├── JOB_AccountBalanceAggregation_0.1.item
│   └── JOB_InterestCalculation_0.1.item
├── metadata/
│   ├── connections/                  # Database connection definitions
│   │   ├── Oracle_CoreBanking_0.1.item
│   │   └── Postgres_DataWarehouse_0.1.item
│   ├── fileDelimited/               # File schema definitions
│   └── genericSchemas/              # Reusable schema definitions
├── code/
│   └── routines/                    # Custom Java routines
│       ├── BankingRoutines.java
│       ├── InterestRoutines.java
│       └── RegulatoryRoutines.java
├── context/                         # Context group definitions
│   └── BankingEnvironments_0.1.item
├── sqlPatterns/                     # SQL pattern templates
└── documentation/                   # Generated documentation
```

---

## 🔄 ETL Jobs

### 1. JOB_CustomerOnboarding
**Schedule:** Daily 02:00 AM EST  
**Purpose:** Extract customer master data from Core Banking and load to DWH with SCD Type 2 tracking.

| Source | Target | Volume | SLA |
|--------|--------|--------|-----|
| Oracle CUSTOMERS, ADDRESSES, EMAILS, PHONES | PostgreSQL dim_customer | ~50K records/day | 30 min |

**Key Transformations:**
- Name standardization and concatenation
- SSN masking (XXX-XX-1234 format)
- Address formatting and standardization
- High-risk customer flagging (PEP, risk rating)
- Age calculation from DOB

---

### 2. JOB_TransactionProcessing
**Schedule:** Daily 03:00 AM EST  
**Purpose:** Process daily transactions with enrichment, categorization, and regulatory flagging.

| Source | Target | Volume | SLA |
|--------|--------|--------|-----|
| Oracle TRANSACTIONS | PostgreSQL fact_transactions, ctr_reporting_queue | ~2.5M records/day | 2 hours |

**Key Transformations:**
- Transaction categorization by type and MCC
- Currency conversion to USD
- CTR flagging for cash transactions ≥ $10,000
- Large transaction identification
- Weekend/time-of-day flags for analytics

---

### 3. JOB_FraudDetectionScoring
**Schedule:** Every 15 minutes  
**Purpose:** Real-time fraud scoring using ML model with velocity-based features.

| Source | Target | Volume | SLA |
|--------|--------|--------|-----|
| PostgreSQL fact_transactions | fact_transactions (update), fraud_alert_queue | ~100K records/run | 10 min |

**Key Transformations:**
- 24-hour velocity calculations (count, amount, countries, merchants)
- Amount-to-average ratio
- ML model API call for fraud scoring
- High-risk transaction alerting and email notifications

**ML Model:** Gradient Boosting (fraud_gbm_v2.3.1) - 94% AUC

---

### 4. JOB_RegulatoryReporting
**Schedule:** Daily 06:00 AM EST  
**Purpose:** Generate and file BSA/AML regulatory reports (CTR, SAR) to FinCEN.

| Output | Format | Destination |
|--------|--------|-------------|
| Currency Transaction Reports | FinCEN XML | SFTP to fincen.gov |
| Suspicious Activity Reports | FinCEN XML | SFTP to fincen.gov |

**Regulatory Requirements:**
- 31 CFR 1010.310 - CTR filing
- 31 CFR 1020.320 - SAR filing
- CTR deadline: 15 days from transaction
- SAR deadline: 30 days from detection

---

### 5. JOB_AccountBalanceAggregation
**Schedule:** Daily 11:00 PM EST  
**Purpose:** Capture end-of-day balance snapshots with multi-level aggregations.

| Source | Target | Volume | SLA |
|--------|--------|--------|-----|
| Oracle ACCOUNT_BALANCES | PostgreSQL fact_account_balance_snapshot, agg tables | ~1.2M accounts | 1 hour |

**Key Transformations:**
- Balance tier classification
- Dormancy flagging (180+ days inactive)
- Overdraft utilization tracking
- Daily interest accrual calculation
- Customer and branch-level aggregations

---

### 6. JOB_InterestCalculation
**Schedule:** Daily 11:30 PM EST  
**Purpose:** Calculate daily interest accruals for all deposit accounts.

| Source | Target | Volume | SLA |
|--------|--------|--------|-----|
| PostgreSQL balance snapshots, dim_account | fact_interest_accrual | ~800K accounts | 45 min |

**Supported Rate Structures:**
- Fixed rates
- Variable rates (Fed Funds, Prime + spread)
- Tiered rates (balance-based brackets)
- Promotional rates (date-bounded)

**Day Count Conventions:** Actual/365, Actual/360, 30/360

---

## 🔧 Custom Routines

### BankingRoutines.java
- `maskSSN()` - SSN masking for display
- `formatAddress()` - Address standardization
- `categorizeTransaction()` - Transaction categorization
- `getMCCCategory()` - Merchant category lookup
- `getBalanceTier()` - Balance tier classification
- `validateAccountNumber()` - Account validation with Luhn
- `checkStructuringIndicators()` - Anti-structuring detection

### InterestRoutines.java
- `calculateDailyInterest()` - Daily accrual calculation
- `calculatePeriodInterest()` - Period-based calculation
- `calculateCompoundInterest()` - Compound interest
- `calculateTieredDailyInterest()` - Tiered rate support
- `calculateAPY()` - Annual Percentage Yield
- `calculateVariableRate()` - Index + spread with floor/ceiling

### RegulatoryRoutines.java
- `mapAlertTypeToSARCategory()` - FinCEN SAR codes
- `generateSARNarrative()` - Auto-generated SAR text
- `maskAccountNumber()` - Account masking for filings
- `isHighRiskCountry()` - FATF list checking
- `exceedsCTRThreshold()` - CTR determination
- `validateTIN()` - SSN/EIN/ITIN validation
- `determineFATCAStatus()` - FATCA classification

---

## ⚙️ Context Configuration

### Environments

| Context | Database Host | Error Threshold | Batch Size |
|---------|--------------|-----------------|------------|
| DEV | dev-oracle-banking.internal | 100 | 5,000 |
| UAT | uat-oracle-banking.internal | 50 | 10,000 |
| PROD | prod-oracle-banking.internal | 10 | 50,000 |

### Key Parameters
- `ORACLE_*` - Core Banking connection
- `DWH_*` - Data Warehouse connection
- `CTR_THRESHOLD` - $10,000 (regulatory)
- `FRAUD_SCORE_THRESHOLD` - 0.80 (PROD)

---

## 🚀 Execution

### Run via Talend Studio
```bash
# Open project in Talend Studio
# Right-click job → Run Job
# Select context (DEV/UAT/PROD)
```

### Run via Command Line (exported job)
```bash
# With default context
./JOB_CustomerOnboarding_run.sh

# With specific context
./JOB_CustomerOnboarding_run.sh --context=PROD

# With context parameters
./JOB_CustomerOnboarding_run.sh --context=PROD --context_param batch_date=2024-11-20
```

### Run via TAC (Talend Administration Center)
Jobs are scheduled via TAC with the following execution plan:
1. JOB_CustomerOnboarding (02:00 AM)
2. JOB_TransactionProcessing (03:00 AM)
3. JOB_FraudDetectionScoring (every 15 min)
4. JOB_RegulatoryReporting (06:00 AM)
5. JOB_AccountBalanceAggregation (11:00 PM)
6. JOB_InterestCalculation (11:30 PM)

---

## 📊 Data Flow Architecture

```
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│  Core Banking   │────▶│   Talend ETL     │────▶│  Data Warehouse │
│    (Oracle)     │     │    Pipeline      │     │  (PostgreSQL)   │
└─────────────────┘     └──────────────────┘     └─────────────────┘
                               │                        │
                               │                        ▼
                               │                 ┌─────────────────┐
                               │                 │  ML Fraud API   │
                               │                 └─────────────────┘
                               │                        │
                               ▼                        ▼
                        ┌──────────────────┐    ┌─────────────────┐
                        │  FinCEN SFTP     │    │  Alert System   │
                        │  (CTR/SAR)       │    │  (Email/SMS)    │
                        └──────────────────┘    └─────────────────┘
```

---

## 🔐 Security Considerations

- All passwords encrypted in context files (enc: prefix)
- SSN stored encrypted (AES-256), masked for display
- Account numbers masked in regulatory filings
- PII fields excluded from logs
- Connections use TLS/SSL
- PROD context requires confirmation before execution

---

## 📝 Version History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2024-01-15 | data-engineering-team | Initial release |
| 1.1 | 2024-03-01 | data-engineering-team | Added fraud detection |
| 1.2 | 2024-06-15 | compliance-team | Added SAR generation |
| 1.3 | 2024-09-01 | treasury-operations | Added tiered interest |
| 1.4 | 2024-11-20 | data-engineering-team | Performance optimization |

---

## 📞 Support

- **Data Engineering Team:** data-engineering@bank.internal
- **Compliance Team:** compliance@bank.internal
- **Treasury Operations:** treasury-ops@bank.internal
- **On-Call:** etl-oncall@bank.internal

## Last Updated: Wed Dec 10 15:05:41 EST 2025
