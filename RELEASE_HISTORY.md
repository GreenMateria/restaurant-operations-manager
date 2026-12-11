# Release History

## v5.0.1 â€” implementation complete, release pending

The v5.0.1 source includes the changes below. The manager confirmed the unified POS production workflow and corrected food invoice import in the dev app. The count-template API fix and the new SYMPHONY alcohol variance workflow still need post-deployment checks. The manager ran the alcohol multi-ingredient PostgreSQL migration on November 17 and confirmed SYMPHONY ingredient saves in the dev app. On December 11, the manager reported updating the API and infrastructure. Desktop publication is still pending confirmation.

- **Local draft recovery, December 11:** Inventory Count refresh fetches new rows before replacing visible entries, preserving them if loading fails. Inventory Count and Labour Hours recovery prompts now require an explicit Discard Draft selection to delete the local copy; Keep Draft and closing the prompt preserve it. The manager's reported load error has not been reproduced. Compilation and the focused local draft storage test passed.
- **Schedule Generator release visibility:** The Labour Management card is commented out for the stable release. The unfinished prototype remains in source and in the packaged JAR, but has no menu entry. Restore the card in `MainView.showLabourMenu()` when the workflow is ready for manager use.

- Added an unpublished Labour Schedule Generator draft preview in the development build. It reads matching weekly Service by Weekday and Hourly Sales workbooks, checks dates/location/daily totals, and uses the supplied 69-day HOH/Stage Pulse history for BOH/FOH hourly demand. The streamlined screen opens to a day-filtered Schedule tab, with Coverage, Budget, and Source Reports grouped separately and planning settings collapsed. Coverage now includes day-filtered FOH/BOH line charts of estimated demand, suggested staff, and usual staff. It shows anonymous start/end shifts, reference labour budgets, and optional average-wage cost versus the 23% ceiling. It does not persist or publish schedules. The supplied completed-week pair reconciled at 733 checks, 1,508 guests, and $40,548.57 in net sales.

- **Schedule Generator handoff, November 17:** The manager confirmed report imports and populated grids and found the first layout cleanup somewhat better. The final line-chart change compiled but has not yet received a visual acceptance check. The Pulse-to-weekly-import forecast, suggested headcounts, 129 shift slots / 551 service hours from the supplied example, and cost assumptions still need manager validation. Employee availability, closer eligibility, paid end times, named assignments, saved drafts, approval, and printing remain open. Work paused at this point by the manager. This is dev-only source, not an accepted stable-release feature; review or exclude it before building a public installer. No schedule API, schema change, or deployment was made. The full handoff is in `docs/SCHEDULE_GENERATOR_DRAFT.md`.

- **Schedule Generator BOH update, November 19:** Labour Setup now offers a primary and optional second position, split-shift eligibility, and Pizza Salad eligibility. The draft assigns BOH employees using either position, availability, and opener/closer flags. Split-shift employees can receive two nonoverlapping shifts in one day, including back-to-back shifts. One existing Cook slot at lunch and one at dinner become Pizza Salad slots, keeping the cook baseline unchanged. SQLite and PostgreSQL schema 28, Cloud API changes, and an Admin Tools migration action are prepared in source. The Cloud migration and API update have not been applied or deployed; the named schedule still needs manager review and remains unpublished.

- **Opening cook prep and manual schedule comparison, November 19:** The draft now starts one opening Cook shift at 9 a.m. each day for two hours of kitchen preparation before 11 a.m. service. Sheet45 of the supplied BOH schedule shows Pizza Salad starting at 10:30 a.m. and handing off at 5 p.m.; the draft now uses that pattern while preserving one Pizza Salad service slot in the cook baseline. Preparation is shown separately from service coverage and counted in scheduled hours and the employee's provisional weekly cap. The opener flag and 9 a.m. availability are required. The manager confirmed sheet45's entries represent the November 16–22, 2026 draft week despite 2025 dates stored in the workbook. This is a source-only scheduling change awaiting manager review.

- Alcohol Sales Mappings now supports several inventory ingredients for one MICROS PLU or SYMPHONY item name. The list shows one sold beverage per row; opening it shows all ingredient lines with Add/Edit/Deactivate actions, following the Production Profiles pattern. Each ingredient has its own product, amount, unit, and product category. Existing mappings remain valid as one-ingredient drinks. SQLite schema 26 migrates existing rows; The manager applied `scripts/Alcohol-Multi-Ingredient-Rds-Migration.sql` and confirmed SYMPHONY saves. Mixed wine/liquor variance tests passed for both SYMPHONY and MICROS; live MICROS validation is pending. The manager has not yet reconciled a completed mixed-drink week.

- Administration â†’ POS Catalog / PLUs now opens prominent MICROS and SYMPHONY choices. MICROS opens the legacy PLU editor; SYMPHONY opens the name-based catalog. Removed the nested New POS Catalog shortcut from the MICROS editor. Desktop navigation only.

- SYMPHONY alcohol-product assignment is maintained under Alcohol Department > Sales Mappings. Alcohol Variance detects the weekday workbook, uses mapped new POS names and validated week totals, and keeps legacy PLU mappings separate. Focused tests cover the new source, repeated rows, and legacy behavior. Manager validation with a completed alcohol week remains pending.

- Labour Setup now separates employees into Active and Inactive tabs. Active employees open by default; inactive employees remain searchable and editable for reactivation. No API or schema change.

- Food CSV invoice import now shows notable price increases immediately after the imported lines load. LineItemList imports prompt for the missing invoice date and number before checking prices and carry those details into reconciliation. Save checks again for edits or changed invoice details, but skips the repeat prompt when the flagged prices are unchanged. If the import-time check is unavailable, the existing save-time review remains available. The manager tested the corrected dev-app import and reported it working perfectly. Desktop-only; no API or schema change.

- Removed the redundant Production â†’ POS Production Mappings card and its older usage-report action. Administration â†’ POS Catalog / PLUs remains the entry point for POS item and production-profile mappings; Production â†’ Weekly Production remains the usage-report workflow. No data or API change.

- Fixed Food/Alcohol/Supplies count-template line add and edit in the Cloud API. PostgreSQL stores `paired_packaging` as an integer; the API sent a boolean and returned HTTP 500 on add. The desktop now shows a save error and selects the newly added line after reload. Repository tests pass. The API fix is part of the pending v5.0.1 rollout.

- Weekly Production's single **Import Usage Report** action detects legacy PLU and SYMPHONY weekday workbooks automatically. Removed the separate new POS preview button. SYMPHONY import uses report footer dates to interpret weekday columns, reads only the top selected-week table, sums repeated item rows within it, validates mapped items, generates profile-based quantities, and saves to the manager-selected Monday-to-Sunday production week by weekday. The date picker defaults to Monday and requires a Monday for SYMPHONY imports. Desktop SQLite and API source label days and read quantities by actual weekday. Daily/Week to Date mismatched mapped items block save with their names; unmapped items are excluded. Import failures print the report path and full stack trace to the dev console; the popup shows a bounded, scrollable summary. The manager confirmed the import and Monday-to-Sunday tabs work in the dev app on November 16. Mixed-source overlap handling is outside v5.0.1 scope.

### Earlier transition development notes (superseded)

The October 2026 entries below record the earlier preview-only implementation. Their statements about unfinished saved production do not describe v5.0.1.

- Manager tested the new POS catalog import and searchable profile picker, then confirmed the usage preview's names, dates, quantities, and mapping status looked accurate. The manager also reviewed the production-impact dry run and reported that it looked good. Saved new-POS production, prep sheets, a full-week report, and mixed-source periods remain untested and unreleased.
- Planned completion: one uncluttered Weekly Production workflow with report-format detection and review, store preference, source-aware catalog maintenance, date-based legacy/new-POS combination without overlap, TEST-store save/prep-sheet checks, and separate new-POS sales and alcohol import work after representative reports arrive. See `POS_TRANSITION.md` for details.
- Added a separate read-only Production Impact dry run to the New POS usage preview. It calculates production quantities by actual weekday for mapped names using existing profile lines and yield factors. It never saves a production week. A focused database test verifies weekday mapping and absence of saved weeks. Desktop-only.
- Added a read-only New POS usage preview under Weekly Production. It maps weekday columns to the report footer dates, displays candidate item quantities and catalog/profile status, deduplicates identical repeats, and flags conflicting repeated rows. It does not generate or save production. Both supplied partial reports parsed; focused preview test passed. Desktop-only.
- The New POS Catalog production-profile picker now filters profiles as the manager types, matching the existing legacy POS profile picker. Desktop-only; no API or schema change.
- Added a separate new-POS catalog with manager-reviewed discovery of item names from weekday usage reports, manual name entry, and assignment to existing production profiles. Legacy PLUs remain separate. Added SQLite migration 25, a store-scoped RDS migration/API route, and a named Admin Tools schema action. The API was deployed October 29, 2026; the manager confirmed the catalog works against it, although the live schema-version value has not been independently queried. Saved new-POS usage and weekly production generation are not supported yet.
- Re-ran the API deployment after finding the prior SAM change set had stopped at its confirmation prompt. CloudFormation reached UPDATE_COMPLETE, Lambda was Active with a Successful update, and `/health` returned `ok` at 5:50 p.m. Toronto time. The manager subsequently confirmed the authenticated new POS catalog works in the dev app.
- Began POS transition safety work. Weekly Production and the legacy POS Catalog importer now reject the observed new-POS weekday report before saving. Weekly Production also rejects imports with no active legacy PLU matches before saving a generated week. Saved new-POS production import still needs a completed-week report and further validation. Focused POS import tests passed.

## Earlier v5.0.0 planning notes

The manager confirmed 5.0.0 was published October 26, 2026. Publication statements within the entries below were recorded before that confirmation and have not been reconciled item by item with the release artifact.

- Added a non-blocking invoice price increase review to Food CSV import and manual Food, Alcohol, and Supplies invoices. Each positive line is compared with the quantity-weighted unit cost over the previous 28 days, or the latest purchase within 180 days. Increases of at least 15% and $2 estimated impact are marked on the entry screen, with a single Review action showing details. Credits, absent history, and the current invoice on overwrite are excluded. Added a store-scoped API history route; this API change and the desktop update are not yet deployed or published. No schema or Invoice History report change.
- Validation for the price review and supplier work: 58 desktop tests passed, six optional UI tests were skipped, and 33 API tests passed. The new price review still needs a workstation check after the updated API and desktop are installed.
- Invoice entry now suggests supplier names already used by the signed-in store and accepts new names, reusing existing spelling for case/spacing variants. Duplicate checks and overwrites now match supplier plus invoice number, so one supplier's invoice cannot overwrite another supplier's invoice with the same number. Added authenticated supplier-list, scoped-check, and scoped-delete routes; the new desktop requires the scoped routes while old API number-only requests remain supported for old clients. No schema migration. Manager reports API deployed October 26, 2026; desktop publication is pending. Additional supplier CSV layouts await sample exports.
- Added a horizontal cost-percentage chart above the Weekly Cost Report text, with consistent colours for Food, Beer, Wine, Draught, Import Draught, and Liquor. It plots each category's usage against matching net sales and omits categories without positive net sales with a visible note. The Cloud API response adds structured category rows while keeping its existing report text; manager reports the API deployed October 26, 2026, and desktop publication is pending.
- Added a supplier dropdown to Reporting â†’ Invoice History. It offers All Suppliers and the supplier names found in invoice history, filters the list locally, and clears stale invoice details when the filter changes. Desktop-only; not published.
- Invoice CSV import now asks for the supplier name during reconciliation and saves it on the invoice and newly created SKU aliases. Reconciliation runs before unknown-SKU mapping so both use the same name. Visible import wording no longer assumes GFS; supported CSV layouts are unchanged. Desktop-only; not published.
- Made the existing-product picker searchable when mapping an unknown SKU during invoice CSV import. Managers can type a product name, category, or SKU, and mapping requires selecting a matching product. Desktop-only; not published.
- Supplies count templates can mark takeout packaging as paired bottom/lid sleeves. Count entry saves the two sleeve numbers separately and sums them for the existing quantity and valuation. The Supplies order guide and printed sheet show the closing bottom/lid breakdown. Existing totals remain intact, with old component breakdowns unknown until recounted. SQLite migration 24 and the RDS migration are applied; the API was deployed October 24, 2026. Desktop update not published.
- Added finalized GFS `InvoicesList.csv` import alongside LineItemList. It pre-fills invoice number/date, summed item tax, and original invoice total; shows billed weight for reference; rejects mixed invoices; and suggests original ordered quantity for confirmation on billed zero-quantity rows. Shipping/other residual charges remain manual, and billed weight does not yet replace configured inventory conversion. Desktop-only; not published.
- Invoice CSV import failures now show an expanded, copyable stack trace with a **Copy Error Details** button to help diagnose supplier rows that fail parsing. Desktop-only; not published.
- Finalized GFS invoice import now accepts `0`/`1` as well as `N`/`Y` in split and weight indicator columns. When a billed row has zero received quantity, the desktop prompts for the paper-invoice quantity and preserves the billed line total; cancelling aborts the import. Desktop-only; not published.
- Added a guided **Enter Case Prices** action to the GFS invoice preview for catch-weight items billed at different prices per case. It sums the entered paper-invoice case amounts into the line's exact extended cost and uses their average as case cost. The existing one-line invoice storage remains unchanged; individual case amounts are not retained after save. Desktop-only, no migration or API deployment. Not published.
- Validation: all 48 default desktop tests passed, including catch-weight case-price totals and input validation. The new dialog still needs an interactive workstation check before publication.

- Added local recovery drafts for Cloud API Labour Hours and Food/Alcohol/Supplies count entry. Drafts retain raw field text per store and record, prompt on reopening, and clear after a successful save. Count saves and completion now require loaded line values and reject stale edits atomically (HTTP 428 missing preconditions, 409 conflicts). API deployed October 24, 2026; desktop not published.
- Validation: 46 default desktop tests and 27 API tests passed, plus the native PostgreSQL and authenticated JavaFX operational integration script. Interactive workstation draft recovery and installer upgrade still need checking before publication.

- Added a 30-minute Cloud API inactivity lock with a one-minute warning. The desktop clears its store token, asks the API to revoke the session, and requires sign-in to the same store to resume open work. Switch Store also revokes its prior token. Added `POST /auth/logout`; no schema migration. API deployed October 24, 2026; desktop not published.
- Verification passed: 45 default desktop tests and 23 API tests. JavaFX window behavior still needs an interactive desktop check before publication.

- Added Synchronize with Template to in-progress Food, Alcohol, and Supplies counts. Adds missing active template products at zero quantity, preserves saved quantities/units/conversions and unsaved regular or weighted entries, and lists added products. Repeat/concurrent synchronization does not add duplicates; completed counts and other stores are rejected. Existing count lines stay visible when their template rows are removed. API deployed October 24, 2026; desktop not published.
- Verification passed: 38 default desktop tests, 22 API tests, and six optional authenticated JavaFX scenarios (44 desktop scenarios executed in total).
- Completed native PostgreSQL and authenticated JavaFX verification: nine repository scenarios and six screen scenarios passed. The runtime checks fixed Labour revision tokens lost during screen normalization and overlapping API requests sharing a JDBC transaction. Added scripts/Test-OperationalIntegration.ps1 for repeatable isolated checks.

- Added Labour edit-conflict protection: stale Labour Hours, Net Sales, Tip Pool, and full-day saves are blocked before overwriting newer data. Entries remain on screen for review before reloading; unchanged amount dates are skipped, and weekly hours saves are atomic.
- Labour APIs now require loaded-value/revision preconditions (HTTP 428 if missing; HTTP 409 on conflict). No schema migration. API deployed October 24, 2026; older desktops cannot save Labour data until updated. Desktop not published.
- Added regression coverage for conflicting/independent edits, store isolation, empty weeks, rollback, waiting writers, client requests, and retained edits. Default API SQL tests run using a disposable SQLite lock adapter; native PostgreSQL and actual authenticated two-screen checks also passed on October 12.

- Fixed stale Daily Labour Cost saves overwriting newer Tip Pool amounts. Save Net Sales and Save Tip Pool now update only their respective amount, preserving other amounts, saved hours, and finalization. All 28 desktop tests and 11 API tests passed, including stale-screen regression coverage. No schema migration. Older desktop versions retain the previous full-day save behavior.
- Operator deployed the updated API through Admin Tools on October 9, 2026. Verified `esm-operations-api` at UPDATE_COMPLETE, Lambda Active with Successful update status, and API health OK at approximately 11:30 a.m. Toronto. Live authenticated amount saves were not exercised. Updated desktop publication/installation remains pending verification; API deployment alone does not update client behavior.

- Consolidated current technical documentation into PROJECT_REFERENCE.md with a contents list, schema, implementation standards, API instructions, infrastructure/recovery, status, and priorities. Superseded documents are preserved under docs/archive/2026-10-08; manager/operator guides and release histories retain their separate purposes.
- Changed Food invoice import to finalized GFS LineItemList CSV files, using actual received quantities and billed line totals. Invoice number/date, shipping, HST, and paper grand total are entered at save; saving requires exact reconciliation. Clarified preview merchandise labels and rejected delivery-order exports.
- Verified the supplied finalized invoice balances at $4,843.04 merchandise + $25.50 shipping + $46.14 HST = $4,914.68, with undelivered peppers skipped and weighted beef imported at $91.56. Manager confirmed the workflow on October 8, 2026; all 27 desktop tests passed.
- Documented product-based quantity conversion and the accepted variable-weight limitation: billed cost is exact, but converted weight and cost per lb/kg are approximate when actual weight differs from configured case weight. No API deployment or database migration is required.
- Fixed Alcohol Variance showing RED/WHITE count-sheet sections for mapped wines with zero recorded sales. Active mapping categories now remain available at zero sales, so these products appear under WINE in both All Alcohol and WINE reports.

## v4.2.0

Date: 2026-09-13

### Alcohol Variance Import Fix (2026-10-03)

- Fixed wine sold quantities appearing as zero when wine rows fall between the production import's KDS start and X41 Note.ESM end headings.
- Alcohol Variance now reads the selected usage report using active Alcohol Sales Mapping PLUs throughout the sheet, without requiring those PLUs to remain active in the shared POS catalog. Production retains its existing KDS exclusion.
- Verified the supplied sales mix file returns 25 sales across six domestic wine PLUs; all 22 automated tests passed, and the manager confirmed the variance report works correctly.
- This is a desktop import fix; no API deployment or database migration is required.

### Shared POS Catalog

- Updated KDS exclusion and cleanup to end at X41 Note.ESM; cleanup refuses deletion if that end heading is missing after the KDS start.
- Moved shared POS item import and maintenance to Administration â†’ POS Catalog / PLUs for discoverability from Alcohol and Production workflows.
- Kept production profile assignments and usage-report import under Production â†’ POS Production Mappings.
- Clarified catalog XLSX columns: A for item names and B for PLUs.

### Branding And Presentation

- Rebranded the desktop application as StoreOps Manager with neutral app/window/update wording.
- Replaced the bundled restaurant logo and Windows icon with a generic operations icon.
- Updated release packaging metadata so new installers use StoreOps Manager naming and a neutral vendor value.
- Removed old branded installer assets from GitHub Releases while preserving required POS/import report normalization.

### UI Shell

- Added a maximized launch experience for manager workstations.
- Added a polished card-based home dashboard with version, database mode, and signed-in store status.
- Applied the same card-based navigation layout to Food, Alcohol, Supplies, Production, Labour, and Reporting menus.
- Added an About panel with version, database, store, and app-scope details.
- Added Switch Store in the sidebar so users can return to Store Login without restarting the app.
- Fixed standard dialog text visibility when dark app styles are loaded.

### API Invoice Import

- Fixed API-mode imported GFS invoice saving so unknown supplier SKUs are validated against cloud products and aliases before save.
- Added API-backed supplier SKU alias saving and missing-product creation for the imported invoice mapping workflow.
- Changed missing imported-invoice products to return clear validation details instead of a generic invoice-save `HTTP 500`.
- Redeployed `esm-operations-api` in `ca-central-1` on Monday, September 21, 2026.

### Store-Scoped Protected Passwords

- Added store-scoped System administrator and Labour Setup protected passwords for Cloud API mode.
- Stored protected passwords as salted PBKDF2 hashes on the signed-in `locations` row so protected access follows the store across workstations.
- Added first-use Labour Setup handling: when a store has no Labour Setup password yet, the temporary password `LabourSetup!` opens a required create-new-password prompt.
- Added schema migration 22 and `scripts/Apply-LocationProtectedPasswordsMigration.ps1` for applying the protected-password columns to AWS RDS.
- Added `GET /protected-passwords/status`, `POST /protected-passwords/verify`, and `PUT /protected-passwords/{scope}` to the API and deployed them to `esm-operations-api` in `ca-central-1` on Thursday, September 24, 2026.
- Verified the live RDS schema version is 22 and the deployed protected-password routes require a valid store location token.

### Labour Pay Rate History

- Added schema migration 23 with `labour_employee_pay_rates` for effective-dated hourly wage history.
- Added a Rate Effective date to Labour Setup employee wage changes.
- Updated Labour Hours and Daily Labour so unsaved entries use the employee pay rate effective on each work date.
- Preserved historical reporting behavior by keeping already-saved `labour_daily_entries.hourly_wage` snapshots unchanged after later wage changes.
- Added `scripts/Apply-LabourPayRateSchemaMigration.ps1` for applying the schema 23 table to AWS RDS.
- Verified AWS RDS was at schema version 23 with `labour_employee_pay_rates` present, then redeployed `esm-operations-api` in `ca-central-1` on Friday, October 2, 2026.
- Smoke-tested the deployed API after redeploy: `/health` returned `status=ok`, and `/protected-passwords/status` rejected API-key-only requests without a store location token.

## v4.0.0

Date: 2026-09-11

### Multi-Location

- Added Store Login for Cloud API mode.
- Added location credentials and hashed location sessions through `locations` and `location_sessions`.
- Added `POST /auth/login` to the API and desktop login support that stores the returned session token without storing the location password.
- Added `location_id` to Labour Management tables and store-owned operational tables.
- Scoped main API reads and writes by the resolved store location for Labour, Products, Invoices, Inventory templates/counts/order guides, Reporting/Sales periods/valuations/weekly cost reports, Alcohol Profiles/Sales Mappings, and Production/POS Menu/Weekly Production workflows.
- Updated PostgreSQL uniqueness so duplicate-sensitive records such as product SKUs, POS SKUs, sales periods, production names, and production weeks are unique per location instead of globally.
- Deployed the API with location auth required and verified TEST-store isolation from the home store.

### Store Administration

- Added PowerShell tools to list stores, create/reset store credentials, rename stores, apply location schema migrations, apply location-aware uniqueness, and copy setup/master data between stores.
- Added controlled setup-copy support for products, aliases, inventory templates, alcohol setup, production setup, POS menu items, and production product mappings.
- Setup-copy tooling intentionally does not copy invoices, inventory counts, sales periods, labour history, generated production weeks, sessions, or passwords.

### Release Configuration

- Release packaging now bundles `location.login.required=true` by default so updated client PCs require Store Login without manual local configuration.
- Fixed the Store Login dialog startup path for JavaFX 25 by avoiding owner binding before the primary stage has a scene.

## v3.1.3

Date: 2026-09-08

### Labour Management

- Completed Labour Management manager workflow polish on Tuesday, September 8, 2026.
- Updated Labour Hours department headers to use a clearer styled band in the pop-out entry window.
- Fixed the Labour Hours pop-out window so it loads the shared application stylesheet.
- Updated Tip Pool Breakdown net payout amounts to round to the nearest nickel for Canadian cash payout handling.
- Added Tip Pool Breakdown printing with a compact black-and-white employee payout report and totals row.
- Labour Management is accepted as working as intended for the v3.1.3 development build.

### Update System

- Added SHA-256 checksum generation to release packaging.
- GitHub Releases now receive the Windows installer and matching `.sha256` checksum asset.
- In-app update downloads now verify the installer against the published SHA-256 checksum before offering to launch it when a checksum asset is available.
- Added a manual Check for Updates action to the System screen.
- Added a release-script guard for the stable Windows upgrade UUID so future installers keep upgrading the existing installed app entry.

### Alcohol Variance

- Connected Alcohol Variance Report generation to completed alcohol counts, period purchase usage, imported POS usage, and active Alcohol Sales Mappings.
- Added category filtering and actual-vs-sold variance rows for the v3.1.3 development build.
- Converted Sales Mapping ounce/mL portions into inventory-equivalent usage for bottle and keg alcohol products before variance is calculated.
- Added red/green color coding for variance quantity and variance-dollar values.
- Alcohol Variance Report is accepted as complete for the v3.1.3 development build.

## v3.1.2

Date: 2026-09-07

### API Mode / Administration

- Retired direct desktop Cloud PostgreSQL mode from normal app use.
- Changed bundled defaults so new local configs start in API mode.
- Existing `mode=postgres` desktop configs now normalize to API mode on startup.
- Removed direct cloud mode switching, direct cloud connection testing, and upload-this-PC-to-cloud controls from the System screen.
- Kept SQLite as a local cloud-snapshot/backup target rather than a normal daily operating mode.
- Updated backup behavior in API mode so creating a backup downloads a fresh cloud snapshot before copying the local SQLite backup file.
- Moved the System administrator password to local salted PBKDF2 hash storage in `%LOCALAPPDATA%\FoodInventory\database.properties`.
- Added legacy plain-text password migration after successful login.
- Added the local `scripts/Reset-AdminPassword.ps1` password recovery helper.
- Enabled Change Password from the System screen.

### Labour Management

- Added Labour Management Phase 1 and Phase 2 in the development build.
- Added administrator-protected Labour Setup for configurable positions, employees, hourly wages, tip-pool eligibility, uniform-deduction applicability, active/inactive state, target labour percentages, and default uniform deduction settings.
- Added Labour Hours with an inventory-count-style saved-week list and a separate pop-out spreadsheet-style Monday-Sunday Shift 1 / Shift 2 employee-hour entry window.
- Removed employee number, hourly rate, total pay, restaurant header, position total rows, and bottom labour total rows from the Labour Hours entry grid.
- Added Daily Labour Cost as a weekly start/end date range screen with editable daily net sales, BOH labour dollars/percentages, FOH labour dollars/percentages, total labour percentage, and a total row.
- Added Tip Pool with editable daily tip-out pool amounts, tip-pool eligible employee hours, calculated employee daily tip allocations, and weekly totals.
- Added Tip Pool Breakdown with start/end date selection, gross tip allocation, configured per-worked-day uniform deductions for applicable employees, and net payout totals.
- Added `/labour/weeks` for Labour Hours saved-week listing.
- Added Daily Labour API routes `GET /labour/daily/{workDate}` and `PUT /labour/daily`.
- Added employee, position, labour group, hourly wage, tip-pool eligibility, and uniform-deduction context to daily labour rows so historical Labour Management views stay aligned with setup.
- Added schema migrations 16 and 17 for Labour Management tables and daily labour snapshot columns.
- Added and deployed initial Labour API routes for setup and Labour Hours bulk load/save.
- Added `scripts/Apply-LabourSchemaMigration.ps1` to apply the Labour schema to AWS RDS through a schema-capable admin user without storing the admin password.
- Deployed Labour API updates for Daily Labour Cost, Tip Pool, Tip Pool Breakdown support fields, and Labour Hours saved-week listing on Monday, September 7, 2026.

### Printing

- Fixed Inventory Count Sheet printing after the v3.1.1 stable release so count sheets dispatch after printer selection.
- Inventory Count Sheet printing now creates the page layout after printer selection, scales pages to the selected printer's printable area, and shows a clear print-failure alert.
- Alcohol count sheet printing now uses the API-backed alcohol profile client in Cloud API mode.

## v3.1.1

Date: 2026-09-05

### API Migration

- Completed API migration across the normal desktop workflows.
- Normal users no longer need to configure direct client database connections.
- Added a database status indicator for clearer runtime mode and connection visibility.
- Updated the deployed API health version to `3.1.1`.
- Added SAM-managed API Lambda log retention and imported the existing CloudWatch log group into the stack.

## v3.0.6

Date: 2026-08-31

### UI Reliability

- Fixed shared combo box support.

### API Proof

- Started a standalone API proof for moving PostgreSQL credentials off client PCs.
- Added local `GET /health` and `GET /products` endpoints.
- Added AWS Lambda/API Gateway deployment support.
- Deployed proof stack `esm-operations-api` in `ca-central-1`.
- Verified deployed `GET /health` returns version `3.0.6`.
- Verified deployed `GET /products` requires `x-api-key` and returns active products from AWS RDS.
- Added initial desktop API mode support with API URL/key configuration, System API health testing, and read-only Product list loading through the deployed API.
- Added deployed `GET /pos-menu-items` and read-only desktop POS Menu Items loading through API mode.
- Added deployed Alcohol Sales Mappings API endpoints for list, add, edit, and deactivate, and wired the desktop Alcohol Sales Mappings screen to use them in API mode.
- Migrated Food Department API mode workflows: Products, Import Invoice, Manual Invoice, Count Templates, Inventory Counts, and Order Guide.
- Migrated Alcohol Department API mode workflows: Products with alcohol profile maintenance, Manual Invoice, Count Templates, Inventory Counts, Order Guide, Product Profiles for weighted counts, and Sales Mappings.
- Added Production API backing in the development build for production setup, POS menu item maintenance/import/KDS cleanup, Weekly Production generation/loading/refresh/override saves, product mappings, and Freezer Pull manual quantities.
- Deployed Production API routes to `esm-operations-api` and read-only smoke-tested production setup, POS, weekly production, product mapping, and Freezer Pull endpoints.
- Deployed Food and Alcohol API routes to `esm-operations-api` and smoke-tested protected read endpoints, count-line loading, order-guide generation, alcohol profile loading, and missing-key `401` behavior.
- Confirmed Production CSV/report import and Weekly Production generation work in API mode.
- Added the missing Log4j runtime provider required by Apache POI so production report imports no longer print a missing logging provider warning.
- Supplies Department API mode was implemented and deployed after the initial v3.0.6 release notes.
- Reporting/Sales API mode was implemented and deployed for Invoice History, Sales Entry/import persistence, Inventory Valuation, and Weekly Cost Report generation.
- Product support gaps were implemented and deployed: GFS product guide CSV parsing remains client-side, normalized products are upserted through the API, and product purchase history loads through the API.
- The SAM template now uses one proxy API Gateway trigger for the Lambda router to avoid Lambda resource-policy size limits as the API surface grows.
- Administrative upload/download sync was implemented and deployed through the API; local SQLite backup/restore remains local file-copy behavior.
- Release packaging now generates an ignored API-mode config resource from release-time secret values, so updated client installs can be configured automatically without committing API credentials.

## v3.0.5

Date: 2026-08-30

### Navigation / UI

- Renamed the main department navigation to Food Department, Alcohol Department, and Supplies Department.
- Added alcohol-specific Sales Mappings and Variance Report entry points under Alcohol Department.
- Removed the generic Variance Reports placeholder from the Production menu.
- Added shared UI styling for section titles, status bar, danger buttons, and primary-button hover states.

### Alcohol Variance

- Added schema migration 15 for `alcohol_sales_mappings`.
- Added Alcohol Sales Mappings screen for POS SKU/PLU to alcohol inventory product setup.
- Included alcohol sales mappings in PostgreSQL schema initialization and cloud upload/download table sync.
- Reused the existing Production POS Menu Items catalog in Alcohol Sales Mapping add/edit dialogs through a searchable POS item picker.
- Kept manual POS SKU/name entry available as a fallback, while the normal mapping workflow now fills those fields from the selected POS item.
- Added a placeholder Alcohol Variance Report entry point under Alcohol Department for the next calculation step.

### Cloud / UI Reliability

- Migrated the active cloud database target from Aiven PostgreSQL to AWS RDS PostgreSQL after a successful dump/restore and application load test.
- Added and verified restricted AWS RDS `operations_app` access for normal installed-app use.
- Avoided repeated PostgreSQL create/index attempts when `alcohol_sales_mappings` already exists, allowing lower-access cloud app users to open Sales Mappings after schema setup.
- Improved menu-open error dialogs with root-cause text, console stack traces, and expandable details.
- Adjusted shared searchable ComboBox behavior to cap live popup matches for large POS/product lists and reduce JavaFX VirtualFlow warnings.
- Fixed the shared production-module view toolbar initialization order used by Production and Alcohol Sales Mapping screens.

### Alcohol Products

- Fixed saved keg-size display so reopening an alcohol product shows the saved container type instead of defaulting visually to Full Keg.

### Cloud Performance

- Reduced PostgreSQL connection-pool validation round trips for recently validated idle connections.
- Batch-loaded alcohol profile data in alcohol inventory count entry and count-sheet printing paths.

## v3.0.4

### Alcohol Manual Invoice

- Fixed alcohol manual invoice entry to include `FOOD` reporting-category products for non-alcohol beverages purchased from alcohol suppliers.
- Confirmed the alcohol manual invoice FOOD-item fix is implemented and working as intended.

## v3.0.3

### Alcohol Manual Invoice

- Updated alcohol manual invoice entry to include FOOD-category products for non-alcohol beverages bought from alcohol suppliers.
- Fixed HST Included and Bottle Deposit Included checkbox label visibility.

## v3.0.2

### Alcohol Manual Invoice

- Updated the alcohol manual invoice product list to include `FOOD` reporting-category products for non-alcohol beverages purchased from alcohol suppliers.
- Styled the HST Included and Bottle Deposit Included checkbox labels so they are visible on the dark invoice screen.

### Cloud Performance

- Batched inventory count line quantity updates into one transaction for Save Quantities and Complete Count.
- Moved inventory count save/complete work to a background JavaFX task so cloud writes do not freeze the app window.
- Moved Sales report import and Sales Period save work to background tasks.
- Moved Weekly Production usage report import/generation to a background task.
- Batch-loaded active production profile lines during Weekly Production report generation to reduce repeated cloud database round trips.

### Sales Import

- Updated POS Sales import to read fixed sales amount columns instead of guessing from the next currency value in the row.
- Gross sales now imports from zero-based column index `1`.
- Net sales now imports from zero-based column index `3`.

## v3.0.1

### Cloud Database / Sync

- Completed the current work-PC cloud database rollout using Aiven PostgreSQL `defaultdb`.
- Confirmed all current work PCs can connect to the cloud database without error.
- Cloud PostgreSQL is now the normal operating mode for configured work PCs.
- The cloud database is now treated as the accurate master data source.
- SQLite remains the safe default for fresh installs and fallback use.
- Upload This PC to Cloud and Download Cloud to This PC remain administrator migration/recovery tools, not daily sync actions.

### Sales / Reporting Schema

- Added schema migration 14 for net-sales fields on `sales_periods`.
- Current database schema version is 14.

## v3.0.0

### Cloud Database / Sync

- Added controlled hybrid database support with SQLite as the default mode and optional Aiven PostgreSQL cloud mode.
- Added local runtime database configuration at `%LOCALAPPDATA%\FoodInventory\database.properties`, seeded from safe bundled defaults on fresh installs.
- Added password-protected System module controls for testing cloud connection, switching next startup mode, uploading this PC to cloud, and downloading cloud to this PC.
- Added guarded two-way sync through `DatabaseSyncService`; cloud downloads back up the local SQLite database before replacement.
- Added PostgreSQL schema initialization/validation, lower-access app-user runtime support, and an internal PostgreSQL connection pool.
- Confirmed local SQLite upload to Aiven, cloud download back to SQLite, broad DAO/service smoke tests, and manual JavaFX UI testing.

### Performance / Reporting

- Improved Cloud PostgreSQL performance for Weekly Production, Freezer Pull, and Inventory Valuation by batching data loads, adding PostgreSQL indexes, and moving long UI loads to background tasks.
- Fixed Weekly Cost Report department filtering so food and alcohol reports use the selected count department instead of mixing all reporting categories.

### Order Guide

- Added schema migration 13 for `inventory_count_template_lines.order_guide_case_size`.
- Made the Order Guide `Case` column editable and persistent per count template line, while keeping product pack size as the fallback when no override is saved.

## v2.1.6

### Update / Installer

- Added a stable Windows `jpackage --win-upgrade-uuid` to release builds so future installers are linked as upgrades of the same installed application.
- Confirmed the downloaded installer cache is cleaned before each new update download under `%LOCALAPPDATA%\FoodInventory\Updates`.
- Documented that the v2.1.5-to-v2.1.6 update-ready prompt may still appear blank because that dialog is rendered by the installed v2.1.5 updater code; pressing Enter starts the default install action.

## v2.1.5

### Production / Freezer Pull

- Reworked Freezer Pull to load active Freezer Pull production items without a POS usage report.
- Added editable Monday-through-Sunday pull quantities directly in the Freezer Pull table.
- Added persistence for each item seven daily Freezer Pull quantities.
- Recalculated weekly totals when daily quantities are edited.
- Updated Freezer Pull printing for landscape letter output with compact single-page scaling.
- Confirmed Freezer Pull is working as intended and should not be changed unless explicitly requested.
- Confirmed all implemented features through this point are working as intended.
- Fixed the update-ready installer prompt so it appears after the download dialog closes instead of opening as a blank white dialog.

## v2.1.1 (previous codebase state)

### Production

-   Added production item yield factors for automated prep-yield conversion in Weekly Production
-   Added schema migration 12 for `production_items.yield_factor`

### Inventory / Invoice Handling

-   Added invoice subtotal allocation fields on `invoices`
-   Added `invoice_adjustments` for HST, freight, deposits, and other non-inventory charges
-   Preserved non-inventory adjustments outside inventory valuation
-   Fixed manual split-cost alcohol purchases so valuation fallback cost is derived from the actual each cost instead of being reset to zero
-   Added an alcohol-specific manual invoice workflow
-   Added line-level `HST Included` / `Bottle Deposit Included` handling for alcohol paper invoice totals
-   Added exact paper HST / bottle deposit entry for alcohol invoices
-   Added merchandise-category reconciliation so invoice balancing does not distort saved HST
-   Extended Invoice History breakdown to show saved invoice adjustments such as HST and Bottle Deposit

### Project State Notes

-   Current schema version in code is 12
-   Runtime database migrations auto-upgrade older databases on startup
-   `mvn clean test` passes on the current working tree

## v2.1.0

### Update System

-   Added in-app installer download
-   Added download progress dialog
-   Added update-ready prompt and installer launch flow
-   Retained GitHub release lookup and startup background update checks

## v2.0.6

### Update System

-   Added automatic GitHub update checking
-   Added application version display
-   Added background update service
-   Added update notification dialog
-   Added direct link to latest GitHub installer

### Planned

-   Future in-app installer download (no browser required)
