# onboarding-diagnostics Specification

## Purpose
TBD - created by archiving change sprint-01-nucleo-onboarding. Update Purpose after archive.

## Requirements

### Requirement: Initial Onboarding Configuration
The application MUST provide an Onboarding screen in Android and iOS allowing the user to select the installation currency, `CycleFrequency` (`MONTHLY` or `SEMIMONTHLY`), and 1 or 2 cutoff days before seeding defaults.

#### Scenario: Completing Monthly Onboarding
- **Given** a fresh installation with no configured settings.
- **When** the user selects currency `PEN`, `MONTHLY` frequency, and cutoff day `24` and confirms.
- **Then** `app_settings` is persisted, default catalogs are seeded, and the user navigates to the home/diagnostics view.

### Requirement: Local Diagnostics Screen
The application MUST provide an offline Local Diagnostics screen displaying SQLCipher encryption status, `PRAGMA user_version`, database file size, and `PRAGMA integrity_check` result.

#### Scenario: Running Integrity Check from Diagnostics
- **Given** an initialized encrypted database.
- **When** the user opens the Local Diagnostics screen.
- **Then** the UI displays `integrity_check = ok`, current schema version `1`, and SQLCipher active status without network calls.
