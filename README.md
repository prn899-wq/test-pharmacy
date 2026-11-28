# Pharma Stock & GST Billing — Android starter project

A single-shop, offline-first Android starter app with Bengali/English toggle, medicine stock entry, batch/expiry fields, low-stock/expiry overview, GST and non-GST sale mode, and local on-device storage.

## Build an installable APK
1. Install Android Studio (Ladybug or newer) on a computer.
2. Open this folder in Android Studio and allow Gradle sync.
3. Install Android SDK Platform 35 if prompted.
4. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Android Studio will create `app/build/outputs/apk/debug/app-debug.apk`.
6. Copy that APK to the Android phone and install it. For wider distribution, create a signed release APK using **Build → Generate Signed App Bundle or APK**.

## Important scope and safeguards
- This is an MVP starter, not yet a production-validated pharmacy billing system.
- It stores data locally in app preferences. Uninstalling the app or clearing app data can erase records; export/backup is not implemented yet.
- The current invoice summary is shown in-app; PDF/thermal printing, barcode scanning, supplier purchase/returns, customer ledger, audit log, and cloud backup are future work.
- GST is calculated as tax-inclusive from the entered MRP and per-item GST rate. The current simple invoice display does not yet produce a legally complete tax invoice with item-wise taxable value, CGST/SGST/IGST split, place-of-supply logic, HSN validation, or sequential invoice persistence.
- Confirm current GST rates, HSN classification, invoice fields, and applicable pharmacy requirements with your accountant/GST practitioner before using for real transactions.
- Do not enter patient-sensitive data. Add prescription/controlled-drug compliance workflows before any such use.

## Medicine fields
Name, company, batch, expiry (YYYY-MM), quantity, MRP, purchase rate, GST %, HSN.
