# Safi ECG Lab — unpublished expansion draft
Prepared by: Mousa Safi – Senior Medical Instructor

This document is a specification, not a built APK or implemented feature release.
Original materials are governed by ../LICENSE.txt; third-party rights remain intact.

## Teaching differentiation
- Rhythm laboratory: learn, timed recognition, and instructor reveal modes. Inspiration: https://www.skillstat.com/ecg-sim/ ; independent implementation, no copied code/media.
- Case-based self-assessment: clinical context, answer explanation, source link. External reference only: https://ecg.bidmc.harvard.edu/maven/ . No copied cases or images without permission.
- Original coronary-to-lead interactive map with dominance/territory uncertainty, not definitive culprit identification.
- Misconception comparisons: AF/flutter/pre-excited AF; VF/pVT/PEA; Brugada 1/2; de Winter/Wellens/posterior MI.
- Full Arabic/English, RTL/LTR; 10 levels with 20 authored questions each; genuine multiple examples per pattern and transparent coverage counts.

## Phone image pipeline — inactive
Capture/upload alone is not AI analysis. Require image quality/lead-layout checks, signal digitisation, evaluated classification and explicit abstention before reporting hypotheses. Candidate digitiser: https://github.com/felixkrones/ECG-Digitiser . Audit code, weights, dependencies and image-data licences separately; evaluate authorised phone images against known signals. No engine executed or accuracy established in this change.
Do not infer pulse or haemodynamic stability from an organised trace. Require supplied clinical context. No automatic clinical diagnosis or treatment plan enabled; guideline-linked management remains educational pending validation and appropriate review.

## Android delivery gates
Reuse Sites project appgprj_6b0299ec76ac8191b40f565e2a0e5692. Pin and recover latest source, run checks, package offline teaching assets, preserve language/local progress and original-source notices. Validate APK manifest, signature, minimum Android version, installation and UI on device/emulator. Preserve signing-key continuity; no keys committed. Build via GitHub Actions only after code/workflow review and verification that no charges are incurred. No production website deployment. No Google Play upload without Mousa approval.

## Current blocker
Latest Sites source retrieval failed with SSL certificate-chain validation. TLS checks were not disabled. GitHub connection now exposes this repository; it currently had only README and LICENSE. Android SDK/build tools were not found on the execution environment. No APK produced.

## Acceptance review
Show actual screenshots and test evidence; report unfinished work honestly. Clinical references: https://cpr.heart.org/en/resuscitation-science/cpr-and-ecc-guidelines/algorithms/ . Verify current primary guidance before adding clinical text. Copyright notices cannot guarantee prevention of copying or substitute for legal registration.
