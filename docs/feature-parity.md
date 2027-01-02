# Feature parity against Opencycle

Legend: **Leads** = Willow has more or better, **Matches** = roughly equal, **Behind** = Opencycle has more.

## Tracking

- Cycle prediction and honest refusal rules - **Leads** (range-first wording, refusal when history is thin or variable).
- Rich logging (symptoms, moods, discharge, sex, vitals) - **Matches**.
- Period auto-fill and undo - **Matches**.
- Pregnant date ranges - **Matches**.

## Insights

- Patterns and phase association - **Leads** (phase association, cycle-day clusters, co-occurrence, confidence labels).
- Clinician PDF export - **Leads** (one-page A4 on the phone, no network).

## Privacy and data

- Local-only storage, encrypted database - **Leads** (SQLCipher + keystore, no account).
- Encrypted off-phone backup - **Leads**.
- Health Connect round trip - **Matches**.
- App lock (PIN or biometric) - **Leads**.

## Reminders

- Flexible reminders with quiet hours - **Matches**.
- Discreet notification wording - **Leads**.

## Modes

- Pregnancy, TTC, contraception-only, perimenopause - **Leads** (five modes, one shared log).

## Content

- Offline health library and rule-based guide - **Leads** (Opencycle has none).

## Distribution and size

- APK size - **Behind** (Opencycle 3.66 MB; Willow 16 MB arm64 after v2.6.0).
- F-Droid listing - **Matches** (submitted).

## Accessibility

- TalkBack labels and RTL - **Matches** after v2.6.0 (ongoing).

## Summary

Willow leads on privacy, predictions honesty, insights, modes and offline content. It is behind on raw APK size and matches on core tracking.
