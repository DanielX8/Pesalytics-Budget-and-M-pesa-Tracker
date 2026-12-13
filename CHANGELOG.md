# Changelog

All notable changes to Pesalytics are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

---

## [1.6.7] - 2026-12-13 · Accuracy & Billing Fixes

### Fixed
- **Balance checks are no longer expenses**: Balance enquiries and failed payments are ignored, and old wrong entries are removed automatically.
- **Fuliza**: Repayments are recorded again and the amount borrowed is shown correctly.
- **M-Shwari, cash deposits and bills**: Correct totals, deposits no longer count as spending, and paid bills stay paid.
- **Premium**: Subscribing, restoring purchases, promo codes and trial upgrades work as they should.

### Added
- **Delete a transaction** from its details screen.

### Changed
- Pesalytics now requires Android 7.0 or newer.

---

## [1.6.5] - 2026-09-17 · Official Contact & Support Email Integration

### Added
- **In-App Contact Support**: Added direct support email intent to Settings linking to hello@pesalytics.co.ke.

---

## [1.6.4] - 2026-09-17 · Export Station Scroll & Billing Lifecycle Hardening

### Fixed
- **Export Station Action Visibility**: Fixed vertical scroll containment and modal sheet expansion in `ExportStationSheet` to ensure the "Generate & Share" CTA button is always immediately accessible across all screen densities without being clipped or hidden.
- **SubscriptionManager Coroutine Lifecycle**: Hardened Google Play Billing service reconnection logic so child coroutine jobs cleanly recreate upon activity recreation after disconnection, preventing dropped product queries or unhandled purchase updates.

---

## [1.6.3] - 2026-09-16 · Categorized M-PESA Sync Notifications & Direct Transaction Routing

### Added
- **Categorized M-PESA Sync Notifications**: When syncing transactions, receive an expandable system notification with tailored category emojis (Groceries, Fuel, Dining, Bills, etc.) and formatted spend/income totals.
- **Direct Transaction Details Routing**: Tapping on a sync notification or an in-app sync entry opens the detailed transaction sheet for that specific transaction directly.
- **Sync Notification Settings**: Added a toggle in Settings allowing users to customize whether they receive SMS sync summary alerts.

---

## [1.6.2] - 2026-09-15 · 30-Day Free Trial, Pochi Send & Onboarding Polish

### Added
- **30-Day Free Trial**: Extended our free trial from 14 days to a full 30 days! All non-paying and new users automatically receive a fresh 30-day trial upon updating.
- **Pochi Send & Dual-Wallet Filtering**: Outbound Pochi transactions are now classified as Pochi Send, and internal Pochi Transfers appear seamlessly in both Personal M-PESA and Pochi la Biashara filtering chips.

### Improved
- **Onboarding Experience**: Redesigned onboarding illustrations with clean transparent backgrounds and adjusted layout spacing to prevent text overlap on the scroll indicators.

---

## [1.5.9] — 2026-08-24 · Smart Financial Insights & Scheduled Push Notifications

### Added
- **Yesterday's Expenditure Insight (`signalYesterdaySpend`)**: Daily 8:00 AM briefing detailing total yesterday spend, top category breakdown, zero-spend celebrations, and high spending alerts.
- **Weekend Spending Wrap & Bias (`signalWeekendBias`)**: Monday 8:30 AM recap summarizing weekend outflows and identifying Friday–Sunday discretionary spend surges.
- **Frequent Merchant Habit Tracker (`signalFrequentMerchantWeekly` & `signalFrequentMerchantDaily`)**: Mid-week and weekly tracking of repeated payments to favorite Till/Paybill merchants with spend totals.
- **M-PESA Tariff Toll & Saver Tips (`signalCarrierFeesToll`)**: Friday evening check summarizing monthly carrier fee totals and advising on free Till/Buy Goods alternatives.
- **Savings Momentum & Budget Safe Pace (`signalSavingsGrowth` & `signalBudgetSafePace`)**: Recognizes positive net savings into M-Shwari and celebrates staying comfortably under budget.
- **Month-End Survival Gauge (`signalMonthEndGauge`)**: Displays daily spending allowance during the final days of the month to finish safely under budget.
- **Scheduled Smart Notification Cadence**: Background WorkManager cadence intelligently alternating between 8:00 AM Morning Pulse and 7:30 PM Evening Insights.
- **Interactive Insights Cards**: Tappable insight cards with deep-link navigation to transactions, analytics, budgets, and bills.

---

## [1.5.8] — 2026-08-18 · Pochi la Biashara Income & Display Fixes

### Fixed
- **Pochi Receive Classification & Display**: Fixed an issue where customer payments received directly into a Pochi la Biashara account rendered in red with a minus sign as expenses. Incoming Pochi payments now correctly display in income green with a `+` sign.
- **Pochi SMS Regex Hardening**: Updated the Pochi SMS parser to support trailing periods after timestamps (`AM.` / `PM.`) and both "New Pochi balance is" and "New business balance is" Safaricom phrasing variations.
- **Analytics & Exports Income Inclusion**: Added Pochi receive payments to total income calculations across Analytics, PDF/CSV Statement Exports, Financial Reports, and periodic summary notifications.
- **Internal Transfers Display (`TransferBlue`)**: Self-transfers between M-PESA and Pochi/M-Shwari now render cleanly in `TransferBlue` with `↔ KES` and are excluded from expense tabs to eliminate any confusion with real expenses.
- **M-Shwari ↔ M-PESA Transfer Hardening**: Enhanced M-Shwari parser to support Lock Savings, flexible punctuation, and default 'Savings' category, while fully preserving custom user categories.

---

## [1.5.7] — 2026-08-18 · What's New Sheet & Onboarding Polish

### Added
- **What's New Bottom Sheet**: After every app update, a bottom sheet automatically appears on the Home screen listing the latest changes pulled directly from `CHANGELOG.md`. New installs are excluded — it only shows on updates.
- **ChangelogParser**: New utility that reads and parses `CHANGELOG.md` at runtime, powering the What's New sheet dynamically without any hardcoded copy.
- **Onboarding Imagery**: Two new visual slides added to onboarding — an expenses overview slide and a spending drain slide — to better explain Pesalytics' core value before the user grants permissions.
- **Notification Permission (Android 13+)**: Onboarding now explicitly requests `POST_NOTIFICATIONS` on API 33+ devices so bill alerts and spending summaries are guaranteed to arrive.

### Fixed
- **What's New Sheet Timing**: The sheet previously rendered as an overlay during the splash screen, blocking it. It now only appears after the splash has navigated to Home and only on main tab destinations (Home, Analytics, Bills, Settings).

---

## [1.5.6] — 2026-08-10 · Critical Bug Fixes

### Fixed
- **Null-Safety Compile Error**: Resolved an issue in `PesaViewModel.kt` where the billing client state could cause a crash or compile failure when temporarily unreachable.
- **Spend Velocity Math**: Confirmed that `PatternEngine` operates specifically on the real-time month by design, avoiding flawed projections for past dates.

---

## [1.5.5] — 2026-08-07 · Open Testing Release

### Added
- **Premium Subscription Flow**: Added detailed paywall UI and App Store Optimization copy.
- **Privacy & Terms**: Updated deep links to point to the new `pesalytics.co.ke` domain instead of the staging site.

### Fixed
- Assorted bug fixes and stability improvements for Open Testing.

---

## [1.5.2] — 2026-08-04 · Export Station & JSON Backup

### Added
- **Export Station Bottom Sheet**: New dedicated UI for exporting financial data.
- **Custom Date Filtering**: Select predefined ranges (This Month, YTD, etc.) or set a custom date range for PDF/CSV exports.
- **Live Statement Preview**: The Export sheet dynamically shows total transaction count, income, expense, and net values for the selected period.
- **JSON Backup**: Full database serialization for complete app state portability.

### Changed
- **Secure File Storage**: CSV and PDF files are now written to a secure internal `cacheDir/exports` and exposed via Android `FileProvider`, fully complying with Android 11+ scoped storage requirements.
- **PDF Generation**: Removed the hardcoded 20-transaction limit. Reports now cover the exact date range specified.

---

## [1.5.0] — 2026-07-24 · QA Audit Fixes & Billing Upgrade

### Added
- **Where It Goes Chart**: Swapped out the old hardcoded emoji map for proper Material `Icons.Rounded` symbols.
- **Data Migration**: Background script to re-scan all historical transactions and apply the new `MerchantCategoryEngine` categories.

### Changed
- **Settings Screen Cleanup**: Removed the inactive "Report Frequency" selector.
- **Worker Rescheduling**: The `WeeklyReportWorker` now reliably re-queues itself for the following Monday after every run.
- **Play Billing v8**: Bumped `billing-ktx` to `8.0.0` to satisfy Google Play's 2026 platform compliance requirements.
- **Subscription Math**: Subscription expiry time is now anchored strictly to `purchase.purchaseTime` rather than local device time.

### Fixed
- **Fuliza Limit Math**: Fixed the "highest limit" logic so it accurately reflects your most recent limit from Safaricom.
- **Fuliza Zero-Balance**: The `hasFuliza` state correctly resets to false when your outstanding balance hits zero, and a parsing bug where `"fully paid"` messages were mistakenly classified as partial repayments was fixed.
- **Midnight Spending Math**: Adjusted the `DailySpendWorker` boundaries so transactions at exactly 00:00 aren't double-counted.
- **Stale Hero Balances**: Pochi outgoing payments are now properly included in the balance filter, preventing stale numbers.

---

## [1.4.9] — 2026-07-14 · First-Sync Animation & Bug Fixes

### Added
- **First-Sync Setup Animation** — Replaced the generic loading spinner during the initial M-PESA SMS import with a custom, branded slot-machine animation and bouncing chart.

### Fixed
- **Fuliza Fee Overwrite** — Fixed an issue where Fuliza fees would overwrite the original transaction amount. Fees are now correctly added to the total deduction.
- **M-Shwari Exclusions** — M-Shwari deposits/withdrawals and Pochi La Biashara transfers are now strictly excluded from being categorized as standard monthly expenses.
- **Layout Adjustments** — Adjusted the dashboard list padding so the Floating Action Button no longer hides the last transaction on small screens.

---

## [1.4.8] — 2026-07-07 · UI Enhancements

### Added
- **Day-level Filtering Carousel** — A polished, reusable `DayCarousel` component has been added to the Analytics Dashboard and All Transactions screen. It allows for slicing data into specific 24-hour windows.
- **Analytics Dashboard Integration** — Tapping a day instantly filters the Income, Expenses, Balance Trajectory, and Needs vs. Wants views to represent only that specific day.
- **All Transactions Integration** — Tapping a day filters the transactions list live with a smooth fade-in/fade-out animation. Tapping the selected day again toggles back to the full month view.

---

## [1.4.7] — 2026-07-06 · Bug Fixes

### Fixed
- **Referral Bonus Expiry Bug** — Fixed an issue where consecutive referral bonuses overrode each other. They now stack correctly.
- **Calendar Overflow Bug in Month Selector** — Fixed navigation to a shorter month on the 31st day to avoid silently overflowing to the subsequent month.
- **DailySpendWorker Timezone Bug** — Fixed the calculation of the "due in N days" bill string to accurately compute the number of full calendar days remaining instead of raw millisecond differences.

## [1.4.6] — 2026-07-01 · Payee History, Bill Pausing & Smart Categorization

### Added
- **Payee History screen** — tap any payee/merchant name from a transaction row, the transaction
  details sheet, or a bill's action sheet to open a dedicated full-screen history of every
  transaction with that payee, with a running total paid. Opens with a full-screen "rise up"
  transition rather than the standard slide-and-fade used elsewhere, so it reads as the sheet
  itself extending rather than a new screen opening.
- **Pause/Resume for Bills** — bills can now be paused from the bill action sheet. Pausing
  prompts a choice: freeze the due date (resume exactly where you left off) or keep counting
  (due date advances normally while paused). Paused bills are visually dimmed and tagged with a
  "Paused" badge; a "Resume Bill" action reverses it.
- **Bills tab filters** — Bills screen now has All / Active / Paused tabs. Active sorts
  overdue-and-unpaid bills to the top; Paused shows only paused bills with a total "on hold"
  amount. Overdue and Auto-pay status badges added to each bill row (Auto-pay includes a
  disclaimer that it's a reminder tag only — Pesalytics does not initiate payments).
- **Income / Expenses split on All Transactions** — the transaction list filter is now
  two-tiered: a top-level All/Income/Expenses selector, with the existing type filters (Send
  Money, Paybill, Buy Goods, Withdraw, Airtime, Fuliza) appearing only under Expenses.
- **Smart merchant categorization engine** — new keyword-based engine that auto-categorizes
  common Kenyan merchants (supermarkets, fuel stations, restaurants, etc.) by name, applied
  automatically to new transactions and available on-demand via a new "Re-analyse transaction
  categories" tool in Settings → Data Tools to retroactively re-categorize existing transactions.
- **Granular report notification toggles** — Daily Spend Summary, Weekly Report, and Monthly
  Report now have independent on/off switches in Settings, decoupled from the unrelated High
  Spending Alerts / Budget Alerts toggles they previously piggybacked on.
- **Notification tap deep-linking** — tapping a notification (budget alert, bill alert, goal
  reminder, daily/weekly/monthly report, subscription expiry) now opens the app directly to the
  relevant screen instead of just the home screen.
- **New typeface** — Poppins replaces Space Grotesk as the app-wide font, bundled locally as font
  resources instead of fetched via Google Fonts Provider (removes a runtime dependency on Google
  Play Services Fonts).

### Changed
- **Expense calculations exclude internal transfers** — daily/weekly/monthly spend totals, the
  top-spending-category calculation, and pattern detection now consistently exclude M-Shwari
  transfers, Pochi la Biashara transfers/receipts, and Fuliza, in addition to the existing
  exclusions (receive money, manual income/transfer). Previously some workers only excluded a
  subset, which could inflate reported "spend."
- **Displayed account balance** now ignores Pochi/M-Shwari transfer transactions and zero/blank
  balances when picking the most recent balance, avoiding a stale or incorrect figure from a
  transaction type that doesn't reflect the main M-PESA balance.
- **Promo code redemption made thread-safe** — redemption check-and-write is now synchronized,
  closing a race window where two near-simultaneous redemption attempts of the same code could
  both pass the "already redeemed" check.
- **Marking a bill as paid** now always advances it to the next due date based on its billing
  cycle, regardless of auto-pay status (previously non-auto-pay bills stayed on the same due
  date after being marked paid).
- **Dark-mode secondary text** — `onSurfaceVariant` now uses the secondary text color instead of
  the primary text color, giving muted text proper visual hierarchy in dark mode.
- Goal reminder and weekly bill-alert notifications now use distinct per-goal / per-alert
  notification IDs so multiple goals no longer overwrite each other's notification.
- Notifications are now enabled by default for new installs, matching the onboarding flow which
  already grants the permission and turns it on.

### Fixed
- **Dashboard month selector year bug** — selecting a month "ahead" of the current month no
  longer incorrectly assumed the previous year; the app now tracks year and month together and
  only rolls the year when actually scrolling across a Dec↔Jan boundary.
- **Notification toggle confirmation** — toggling notifications on/off in Settings now shows a
  toast confirming the new state.
- **Daily/weekly reports silently blocked** — the Settings and Export screens were writing and
  reading the same SharedPreferences key for two unrelated purposes, which silently suppressed
  daily/weekly report notifications for some users regardless of their notification toggles.
  Resolved by giving each report type its own dedicated preference (see Added: granular report
  toggles) and removing the now-dead `ReportWorker.kt`, whose only job — a generic placeholder
  notification — was already superseded by `DailySpendWorker`, `WeeklyReportWorker`, and
  `MonthlyReportWorker`.
- **"Yesterday" grouping on the Dashboard recent-transactions list** — was computed via a
  fragile day-of-year comparison that broke across year boundaries (e.g. Jan 1 vs Dec 31); now
  compares against an actual "yesterday" date.
- **Support the Developer no longer exposes a personal phone number** — the tip jar now opens a
  Buy Me a Soda link instead of showing a dialog with a personal M-PESA number.
- **Privacy Policy / Terms of Service** now link to the live GitHub Pages site instead of
  placeholder `pesalytics.app` URLs.

### Database
- Room schema bumped to version 14 (migration 13→14, additive/non-destructive). Adds two columns
  to the `bills` table: `isPaused` and `pauseFreezeDueDate`. No data loss — existing bill rows get
  default values and remain fully intact.

---

## [1.4.3] — 2026-06-25 · Analytics Navigation, Card Reorder & Subscription Polish

### Added
- **WhereItGoes deep-link navigation** — the "Where It Goes" section header is now tappable
  and opens the All Transactions screen. Tapping a donut slice reveals a "View transactions →"
  row below the chart; tapping that row opens All Transactions pre-filtered to that exact
  transaction type (e.g. tapping the Paybill slice deep-links directly to Paybill transactions).
- **Subscription renewal countdown** — when a paid plan is within 14 days of its renewal date
  the Settings plan card switches from "Active" to "Renews in X days" highlighted in orange,
  giving users clear advance notice before they're charged.
- **Tier-specific plan badge** — the subscription badge in Settings now shows the exact plan
  tier ("Monthly ✓", "Quarterly ✓", "Yearly ✓", "Lifetime ✓") instead of the generic
  "Premium ✓", so users can confirm which plan they're on at a glance.

### Changed
- **Analytics card order** — re-sequenced for a cleaner narrative arc:
  Month Comparison → Where It Goes → Largest Transactions → Top Payees → Income Sources →
  Account Balance → Spend Velocity → Total Fees → Budget vs Actual → Patterns.
  Breakdowns (who/what) now appear before trajectory (balance, velocity) and supporting
  detail (fees) moves to the end.
- **Green color consistency** — resolved clashing green shades across Settings and Dashboard:
  icon container backgrounds in Settings now use the same `HeroGreen` base as their icon tint
  (previously mixed `AccentGreenLight` backgrounds with `HeroGreen` icons); the Money In arrow
  on the hero card changed from `AccentGreenLight` (nearly invisible on the bright gradient) to
  white, matching the rest of the hero card text.

---

## [1.4.2] — 2026-06-22 · Analytics Dashboard Expansion & UI Polish

### Added
- **Balance Progression Chart** — new line chart in Analytics showing account balance over the
  selected month using the `balanceAfter` field recorded on every transaction. Displays peak,
  lowest, and current balance stats below the chart.
- **Largest Transactions card** — surfaces the top 5 biggest individual expenses for the month,
  ranked with payee, transaction type, date, and amount. Identifies high-impact transactions
  that drive the monthly total.
- **Top Payees card** — groups expenses by payee, ranks the top 5 by total amount paid, and
  shows a proportional bar and % of total expenses for each. Answers "who specifically got
  your money" beyond the type-level donut chart.
- **Income Sources card** — mirrors Top Payees for the income side: who paid you, how much,
  and their share of total income received this month.
- **Budget vs Actual card** — bridges BudgetPlanner and Analytics. Shows each category budget
  as a progress bar (spent / limit) color-coded green (<70%), orange (70–99%), red (≥100%).
  Overall budget gets a taller bar. Both data sources are already wired to `selectedMonthIndex`
  so past-month navigation works automatically. Card is hidden when no budgets are set.
- **Spend Velocity dual-line chart** — replaced the stats-only banner with a Canvas line chart
  overlaying current-month vs previous-month daily spending side-by-side for instant visual
  comparison.
- **Pesalytics landing page** added to onboarding flow.
- **NeedsVsWantsCard** is now tappable — navigates directly to the Needs/Wants settings screen.
- **Dark mode accent polish** — `HeroCardDarkGreen` (#1A4D2E) token added; interactive controls
  (toggles, segmented selectors, chips) use a theme-aware green in dark mode.

### Changed
- **R8 full mode enabled** (`android.enableR8.fullMode=true`) for smaller, more aggressively
  optimised release APKs.
- **Promo code registry rotated** — all 100 hashes (10 Lifetime, 20 Yearly, 20 Quarterly,
  50 Monthly) refreshed.

### Fixed
- Notification permission prompt timing corrected — now fires after onboarding completion
  rather than at app launch.

---

## [1.4.1] — 2026-06-22 · Audit Fixes, Notification Bridge & Real Reports

### Fixed
- **Monthly income/expense queries missing upper bound (critical)** — All DAO queries for
  `getMonthlyIncome` and `getMonthlyExpense` lacked an `endOfMonth` bound, causing them to
  return cumulative totals from the start of the month onwards rather than the selected month
  only. Both queries now require and enforce `timestamp < :endOfMonth`. The `uiState` combine
  was also reading `currentMonthStart.value` as a side-channel; replaced with a `MonthlyStats`
  flow that derives `endOfMonth` inside `flatMapLatest` and passes it through correctly.
- **`checkBudgetThresholds()` used stale month end** — The budget threshold check was calling
  `getMonthlyExpense` with only the start timestamp; it now computes and passes `endOfMonth`.
- **Monthly worker included transfers in expenses** — `MonthlyReportWorker` was summing
  `MANUAL_TRANSFER` transactions as expenses. Those are now excluded.
- **Daily worker compile error** — `DailySpendWorker` was calling the old single-argument
  `getMonthlyExpense(start)` which no longer existed after the DAO fix. Updated to pass both
  `startOfMonth` and `endOfMonth`.
- **Workers had no in-app notification bridge** — Daily, weekly, and monthly workers posted
  system notifications but never surfaced anything in the in-app bell. Workers now write
  pending messages to a `pending_in_app_notifs` SharedPreferences key; `PesaViewModel` drains
  and clears this queue into `_notifications` on every app launch.
- **PDF reports showed filler content** — The generated PDF had a hardcoded `/30` daily
  average, a fake CSS gradient "chart", no income data, and "Generated Report" as the date.
  The report now uses real data throughout: actual date range from transaction timestamps,
  correct daily average from the true day span, income in the At-a-Glance card, a real
  category breakdown table with inline progress bars, a top-merchants table, a 6-metric
  summary card, and a full recent-transactions table (last 20, colour-coded).
- **`redeemPromoCode()` blocked the main thread** — SHA-256 hashing ran on the caller's
  thread. Moved to `Dispatchers.Default` inside `viewModelScope.launch`.
- **`PatternEngine` instantiated on every transaction change** — Each `allTransactions`
  emission created a new `PatternEngine()`. Replaced with a singleton instance.
- **Dead `else` branch in promo `when` block** — The exhaustive `when` on `PromoResult`
  had an unreachable `else -> "Unknown promo result."` fallthrough. Removed.
- **`SubscriptionManager.disconnect()` order** — Was cancelling the coroutine scope before
  ending the billing client connection, risking unacknowledged purchases in flight.
  Reordered: `billingClient.endConnection()` now runs before `scope.cancel()`.
- **EARLYBIRD window never enforced** — `play_store_launch_ms` pref was never written
  anywhere, so `daysSince` was always 0 and the 90-day sunset never triggered. Replaced with
  a hardcoded constant `BillingConfig.PLAY_STORE_LAUNCH_MS = 1748044800000L` (2026-05-24).

### Added
- **Pochi la Biashara SMS parsing** — New regex rule in `parseMpesaSms()` maps Pochi
  payments to `TransactionType.POCHI`.
- **SMS Prominent Disclosure dialog** — An `AlertDialog` explaining on-device-only SMS
  processing is shown before the system permission prompt, satisfying Google Play's
  Prominent Disclosure requirement.
- **GitHub Actions release workflow** — `.github/workflows/build-release.yml` builds an
  optimized release APK and publishes it as a GitHub Release on any `v*` tag push or
  manual `workflow_dispatch`.
- **Room schema export** — `exportSchema = true` with KSP `room.schemaLocation` pointing
  to `$projectDir/schemas` so schema diffs are trackable in version control.

### Improved
- **Balance hidden by default** — Hero card balance is now hidden on launch. Revealing it
  starts a 5-second timer that auto-hides it again. Timer cancels if toggled before expiry.
- **First-sync percentage progress** — During the first-ever sync a determinate progress bar
  shows the real import percentage. Subsequent syncs show a thin indeterminate bar and run
  significantly faster via a timestamp high-water-mark query (`AND date > :lastTimestamp`).
- **Weekly notification reports the previous complete week** — The worker previously reported
  the current in-progress week. It now always reports the last fully completed Mon–Sun window.
- **Daily notification enriched** — Body now includes transaction count and the top spending
  category alongside the total spend figure.
- **Weekly notification enriched** — Body now includes top spending category and a
  saved/overspent comparison line.
- **Monthly notification enriched** — Body now includes top spending category and transaction
  count alongside income/expense/savings figures.
- **`onNavigateToSettings` parameter renamed** — `DashboardScreen` parameter was misleadingly
  named; renamed to `onNavigateToBudgetPlanner` throughout (screen, call site in `MainActivity`).
- **`getGreetingMessage()` memoized** — Wrapped in `remember { }` so it doesn't recompute on
  every recomposition inside `LazyColumn`.
- **`getIconForTransaction()` annotation removed** — Function returns a pure value; the
  spurious `@Composable` annotation that made it part of the composition was removed.

---

## [1.4.0] — 2026-06-16 · Fixes, Settings/Subscription Redesign & Polish 🎨

### Fixed
- **Budget limit could not be edited** — editing the overall/category limit silently created
  duplicate `budgets` rows (auto-generated PK + REPLACE), so the displayed value never changed.
  `addOrUpdateBudget` now reuses the existing row's id (true upsert), and **migration 10→11**
  de-duplicates existing rows and adds a unique index on `(category, monthYear)`.
- **SMS parsing was capped** at 500 transactions / 1000 scanned messages. The entire M-PESA
  inbox is now parsed, with a live sync progress indicator (Dashboard + Settings).
- **Settings version footer** was hardcoded to "Version 1.0.0" — now reads `BuildConfig.VERSION_NAME`.
- **"Delete All Data" did nothing** — now wired with a confirmation dialog that clears all tables + prefs.
- **Inaccurate premium claims** removed from the Subscription screen ("Cloud sync & backup",
  "Smart categorization") and replaced with the app's real offline feature set.
- **Per-category budget data was fake** — category "spent" and "Best Month"/"Avg Saved" now
  use real transaction calculations instead of hardcoded placeholders.

### Added
- **Needs vs Wants setting** — a new Settings sub-screen lets you classify each spending category
  as a Need or Want; the Analytics breakdown now respects your choices (keyword list is only a default seed).
- **Onboarding nicknames** — expanded from 5 to 100 names (50 masculine, 50 feminine); "Generate"
  alternates gender each tap and a new "Previous" control steps back through suggestions.
- **Wired previously dead buttons** — Restore Purchases, Rate App, Share App, Refer a Friend, Tip Jar,
  Privacy Policy & Terms of Service (URLs centralized in `AppLinks.kt`).
- Redesigned the **budget limit editor** as a styled bottom sheet (global + per-category).

### Improved
- **Settings & Subscription screens fully redesigned** with premium visual polish and motion matching
  the Dashboard/Analytics language: colored glow shadows, the brand hero gradient on the Plan/Upgrade
  cards, spring press-feedback, and animated sync state. The 882-line Settings monolith was decomposed
  into focused section components.
- **Color consistency** — replaced off-brand slate/indigo status colors and a neon footer accent with
  the brand palette (semantic AccentGreen / WarningOrange / ExpenseRed tokens) across both screens.

### Review-pass fixes (post first build)
- **Duplicate transactions fixed** — removing the SMS cap made full-inbox syncs slow enough that
  overlapping syncs (the Dashboard re-syncs on every visit) could double-insert. Added a guard against
  concurrent syncs, a unique index on `transactions(remoteRef, isFeeTransaction)`, and **migration
  11→12** that de-duplicates any existing rows.
- **Sync feedback** — a short "Syncing…" toast now fires when a sync starts (alongside the top progress line).
- **Needs vs Wants** — centered the title, added a clear Need-vs-Want explainer, and an **Add Category**
  flow (name + Need/Want) so users can classify categories that aren't in their history yet.
- **Settings colors** — the section titles, Plan card "Premium" badge, and the Sync card now use the
  readable hero-card green (the deep forest green is reserved for the Goals/Budget screens). The Premium
  badge is now a white pill so it's clearly visible on the gradient.
- **Onboarding nicknames** are fun finance personas again (Budget Boss, Coin Master, Ledger Lord…),
  still 50/50 with gender alternation + Previous.
- **Notification permission timing** — notification channels are now created lazily (on first
  notification) instead of at app launch, so the notification permission prompt no longer fires
  early during onboarding. Both prompts (SMS + notifications) now appear together after the final
  onboarding slide.

---

## [1.3.0] — 2026-06-09 · Feature Release 🚀

### Added
- **Google Play Billing & Subscriptions** — Full in-app purchase infrastructure with `SubscriptionManager`.
- **Premium Tiers** — Free, Trial, and Premium tiers with Yearly (KES 2,000) and Lifetime (KES 9,999) options.
- **Promo Codes** — System to redeem promo codes for lifetime access, free trials, or tier extensions.
- **Data Export** — Export transactions to CSV or PDF (Premium feature).
- **Data Management** — Added "Delete All Data" option for GDPR compliance.
- **Budget Deletion** — Users can now delete specific budgets in the Budget Planner.

### Improved
- **Accessibility** — Replaced `TrendingUp`/`Down` with `ArrowUpward`/`Downward` and added `semantics` modifiers for screen readers on the Dashboard.
- **Haptic Feedback** — Long-press to copy M-PESA references now triggers a confirming haptic vibration.
- **Settings UI** — Dynamic badges displaying the user's current subscription tier.

---

## [1.2.1] — 2026-06-03 · Patch Release 🛠️

### Bug Fixes

- **Lint / Play Store compliance** — Added `uses-feature android.hardware.telephony required=false`
  to `AndroidManifest.xml`. The app is fully functional on any Safaricom/M-PESA SIM-capable device,
  while non-telephony devices are no longer blocked from the Play Store listing.

- **App startup hang on fresh install (Bug 2)** — The ViewModel `init` block was waiting for
  a non-empty transaction list using `first { isNotEmpty() }`, which suspended indefinitely on a
  brand-new install. Replaced with `collect {}` so the analytics engine initialises the moment the
  first transaction arrives.

- **Bill edits silently reset (Bug 3)** — `updateBill()` was calling `repository.insertBill()`
  instead of `repository.updateBill()`. This caused edits to create a new database row, losing the
  original bill ID and `lastPaidDate`.

- **False budget alerts with wrong amount (Bug 4)** — The daily worker was calling
  `getDailyExpense()` over the full month range (wrong function), producing inflated spend figures.
  Fixed to use `getMonthlyExpense()`. Alerts are now also fully guarded — they only fire when the
  user has actually configured a budget.

- **Deprecated Material icons compiler warnings (Bug 6)** — Replaced all 7 usages of
  `Icons.Filled.ArrowBack`, `Icons.Filled.ReceiptLong`, and `Icons.Filled.TrendingDown` with their
  `Icons.AutoMirrored.Filled.*` equivalents across `BillsScreen`, `BudgetPlannerScreen`,
  `DashboardScreen`, and `FinancialGoalsScreen`.

- **Room migration parameter name mismatch (Bug 7)** — Both `MIGRATION_8_9` and `MIGRATION_9_10`
  used parameter name `database` instead of `db`, mismatching the supertype signature. Renamed to
  eliminate compiler warnings.

- **"Due This Week" total included paid bills (Bug 8)** — The weekly bills summary was summing
  all bills due this week regardless of payment status. Now only unpaid bills contribute to the
  total, so tapping "Mark as Paid" immediately deducts the correct amount from the displayed figure.

- **Monthly report worker date drift (Bug 9)** — The `PeriodicWorkRequest` with a 30-day interval
  drifts by 1–3 days every month (months are 28–31 days). Replaced with a self-rescheduling
  `OneTimeWorkRequest` chain: `MonthlyReportWorker` now computes the exact millisecond delay to
  00:00 on the 1st of next month and re-enqueues itself after each run.

---

## [1.2.0] — 2026-05-28 · Feature Release

### Added
- **Financial Goals** — Savings and debt-payoff goal tracker with progress bars, contributions,
  smart monthly recommendations, and colour/icon personalisation.
- **Weekly & Monthly Report Workers** — Automated push notifications summarising spend vs budget
  each week and full income/expense/savings breakdown each month.
- **Fuliza Overdraft Tracking** — M-PESA Fuliza usage is detected from SMS and surfaced in
  transaction detail sheets with a running outstanding balance.
- **Circular Theme Reveal** — Light/dark mode toggle now animates with a Material You radial
  reveal centred on the toggle button.
- **Notification Centre** — Dropdowns in the top app bar surface all in-app budget alerts,
  weekly summaries, and goal reminders with one-tap dismiss.
- **Frequency Gating** — Prevents duplicate daily/weekly/monthly worker notifications from firing
  multiple times within the same window.

### Improved
- Analytics screen rebuilt with category delta comparisons (month-over-month).
- Bills screen now shows a "Due This Week" summary card above the bill list.
- Budget Planner added per-category limits with progress rings.
- Dashboard hero card upgraded with gradient background, animated balance, and radial glow overlay.

---

## [1.1.0] — 2026-05-26 · Feature Release

### Added
- **PatternEngine** — Analyses transaction history to surface spending patterns, top categories,
  and average daily/monthly spend.
- **Bills Tracker** — Add recurring bills with due-date reminders and "Mark as Paid" workflow.
- **Analytics Screen** — Visualise income vs expense with bar charts and category breakdowns.
- **Package rename** — Application ID changed to `com.Pesalytics.xmqs`.
- Room database migrated to v9 with Fuliza columns; v10 adds `savedAmount` to goals.

### Fixed
- ProGuard/R8 keep rules added to prevent release build crashes on minified builds.

---

## [1.0.0] — 2026-05-24 · Initial Release

- M-PESA SMS parsing and transaction import.
- Dashboard with balance card, recent activity feed, and month selector.
- Manual transaction entry.
- Budget Planner with overall monthly limit.
- Dark / Light theme support.
