# BudgetIt

A personal finance, budgeting, and expense tracker for Android built from scratch with **Kotlin**, **Jetpack Compose**, **Room**, and **Glance Widgets** — 100% offline-first, no subscriptions, no paywalls.

## Features
- **Dashboard:** Income / Expense / Net Balance donut ring, quick actions, Monthly Budgets, Categories carousel, interactive daily Calendar, Recent & Recurring Transactions, and customizable dashboard layout.
- **Transactions:** Horizontal month selector, monthly summary bar, day-grouped ledger, live search, sorting, and filtering by type, account, category, or tag.
- **Analytics:** Week, Month, Year, and Custom date ranges, Day-wise/Month-wise trend bar charts, interactive calendar, multi-category donut breakdown, per-account breakdown, and **PDF report export**.
- **Unlimited Management:** Unlimited Profiles (each with its own currency, defaulting to **TND `د.ت`**), Accounts & Transfers, Budgets, Categories & Subcategories, Tags, Reusable Templates, and Auto-logging Recurring Transactions.
- **Security & Utilities:** 4-digit PIN + Biometric App Lock, Daily Reminders, Home Screen Summary Widget, Local JSON Backup & Restore, CSV Export, and **In-App Updates via GitHub Releases**.

## Releasing a New Version (GitHub Actions + In-App Update)
1. Tag a new release and push it:
   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```
   *(Or trigger **Build & Release BudgetIt APK** manually from the GitHub Actions tab.)*
2. GitHub Actions automatically runs unit tests, builds the signed release APK, and publishes it to **GitHub Releases**.
3. BudgetIt checks `DALI951/budgetit` latest release in-app and prompts you to download and install updates directly.
