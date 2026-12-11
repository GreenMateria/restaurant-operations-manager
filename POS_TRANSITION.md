# POS Transition

_Updated November 16, 2026 for the v5.0.1 release candidate. The implemented MICROS/SYMPHONY catalog and production workflows are complete in source. The manager confirmed the selected-week import and Monday-to-Sunday production tabs work in the dev app. API deployment and desktop publication are pending._

## Context and current status

- StoreOps Manager is a multi-store application. Stores will move from the legacy POS to a new POS at different times, and a store may need reports from both systems during its changeover.
- Version 5.0.0 is the latest published desktop release. The completed changes described here are included in the pending v5.0.1 update.
- The legacy POS exports numbered PLUs. The new POS does not use numbered PLUs, and a master menu-item list is not available to the manager.
- The manager can export a new-POS **Menu Item Quantity Sold by Weekday** workbook. Its item names may therefore need to supply the new-POS catalog incrementally.
- Weekly Production detects the new POS weekday header and routes that workbook to the new POS parser; other usage workbooks continue through the legacy PLU parser. The legacy POS Catalog importer still rejects new POS weekday workbooks, and the legacy production parser requires active PLU matches.
- Administration > POS Catalog / PLUs opens separate embedded MICROS and SYMPHONY pages. SYMPHONY can discover candidate names from a weekday report for manager review, store them separately from legacy PLUs, and assign existing production profiles. Alcohol-product assignments are managed under Alcohol Department > Sales Mappings > SYMPHONY. The profile picker supports typing to search. Candidate discovery uses an item row followed immediately by an exact day-part row, so names without breakdowns may need manual entry. The catalog API routes were deployed October 29, and the manager confirmed catalog imports and profile assignments work through the dev app. Schema 25 is operational, though the exact live `schema_version` value has not been queried independently.
- **Import Usage Report** uses the selected-week weekday table and stops at a second table header for previous-eight-weeks averages. Item rows followed by exact day-part rows are selected; repeated item rows within the selected-week table are summed by day and Week to Date. A daily/Week to Date mismatch on an active mapped item stops the import and names the item. Unmapped or invalid items are excluded. No mapped production lines also stops the import. The manager selects the Monday starting the saved production week; report quantities are assigned by weekday so tabs remain Monday through Sunday even when the source report spans Tuesday through Monday.
- The November 16 `Menu Item Quantity Sold by Weekday (7).xlsx` export showed two weekday tables: the top is selected-week usage and the lower is the previous-eight-weeks average, as confirmed by the manager. The parser now stops at the second header. The top table also contains repeated names with differing quantities; the manager requested summing these rows and confirmed the resulting import works. A completed SYMPHONY alcohol variance reconciliation has not been reported.

## Agreed end state and release path

- Keep one Weekly Production workflow. Automatic report-format detection is implemented. A review of source, dates, and mappings before save is a possible later improvement.
- Keep MICROS PLUs and SYMPHONY text names as separate catalog identities, with both able to reference the same production profile. The two-choice Administration landing screen is implemented.
- Parse each source with its own rules. New POS reports use the manager-selected Monday-to-Sunday production week and match quantities by weekday. For a transition period, combining legacy and new POS quantities by date with overlap protection and source provenance remains future work.
- Preserve the existing legacy sales, production, alcohol, and KDS rules. The dev build now supports text-name alcohol mappings and reads mapped quantities from the new POS weekday workbook for Alcohol Variance. New-POS sales-category parsing remains future work. Validate the alcohol amounts and report period against a real completed week before live use.
- The manager reports that the implemented import and production workflow has been tested and works properly. Mixed-source overlap handling is a separate future feature and will need validation when implemented.
- v5.0.1 implementation is complete in source. Deploy the updated API, verify affected workflows, then publish the desktop update to work PCs.

## Existing application touchpoints

| Workflow | Current implementation | Transition concern |
| --- | --- | --- |
| Sales report import | `PosSalesImportService` reads fixed Excel rows and gross/net columns into `ImportedSalesSummary`. | A new sales layout needs its own parser and category reconciliation. |
| Weekly Production | `ProductionUsageReportImportService` reads PLUs from column B and daily quantities from fixed columns. `WeeklyProductionView` generates and saves a week from one imported report. | The new report has names instead of a PLU column, different weekday order, and extra subtotal/breakdown rows. Reimporting a production week currently replaces its generated data. |
| Alcohol Variance | Legacy reports use active alcohol-mapping PLUs throughout the sheet; new POS weekday reports use separately keyed text-name alcohol mappings. | Reconcile new POS item-level quantities and count periods with a completed real report before live use. |
| POS Catalog / PLUs | `PosMenuItemImportService` imports name from column A and PLU from column B; `pos_menu_items` currently keys imported items by `pos_sku` within a store. | New-POS catalog discovery must work from usage-report item names and must keep source identities separate from legacy PLUs. |

The desktop parses files before sending normal business data through the store-scoped Cloud API. Preserve the existing store isolation and historical records when changing import or mapping storage.

## Observations from the supplied new-POS workbook

Sample: `Menu Item Quantity Sold by Weekday (4).xlsx`, supplied October 27, 2026. The sample remains in the user's Downloads folder; attach it again in a future session if it is unavailable. These are observations from this one export, not a guarantee that every export has the same layout.

- The table header is `Name`, `Wednesday`, `Thursday`, `Friday`, `Saturday`, `Sunday`, `Monday`, `Tuesday`, `Week to Date`. The weekday columns are B through H and the total is I in this sample. Find columns by header text rather than fixed positions.
- The footer's `Selected Week` Excel dates decode to **Wednesday, October 21 through Tuesday, October 27, 2026**. The `Business Dates` field near the top shows October 27. The visible quantities are concentrated on Monday and Tuesday in the inspected rows; do not infer a Monday-to-Sunday reporting period from the file name.
- A menu-item total row is followed by one or more day-part rows. Observed day-part labels are `Breakfast`, `Lunch`, `Dinner`, `Late Night`, and `Snack`. For example, `AYCE Bcn Caesar` totals 122 and its following day-part rows add to 122. Importing both would double-count it.
- Match day-part labels by the entire trimmed name, case-insensitively. Do not skip item names merely because they contain a day-part word; `Lunch Pizza` and `Italian Dinner for Two` appear as item names.
- Category/subtotal rows such as `Appetizers` and `Beer Dom` are present in the same numeric table and must not be treated as menu items or added to usage.
- This earlier partial export repeated many item rows. An exploratory count found 790 candidate rows but only 395 distinct candidate names. The later completed report and manager clarification established that its second table is the previous-eight-weeks average; the current parser ignores that table and sums repeated item rows only within the top selected-week table.
- The workbook includes zero-quantity item rows, but it has not been proven to contain every menu item. Treat discovered names as a growing catalog, not a certified master list.
- The worksheet does not provide a separate numbered PLU column. Some item names contain numbers in parentheses, but their meaning and stability have not been confirmed; do not extract them as IDs without evidence.

### Additional partial export inspected October 29, 2026

`Menu Item Quantity Sold by Weekday (5).xlsx` shows `Business Dates` October 29 and a `Selected Week` footer of **Friday, October 23 through Thursday, October 29, 2026**. Its table header starts at Excel row 34 and orders the days **Friday through Thursday**. This confirms the weekday order changes between exports; match columns by header and dates from the footer. The header appears again at row 963, marking the later average section in this report layout. The sample has negative quantities (for example, a `Dinner` breakdown of -2 for `Add Homeloaf`), so quantity validation must allow signed values where report semantics support them. This is a partial export; Wednesday and Thursday contain quantities, while earlier weekdays are zero.

## Earlier design proposals (partly superseded by the current implementation)

1. Keep a **per-store preferred POS format**. On each import, detect the likely format from report headers, show the detected format, and allow the manager to correct it. This permits legacy and new reports in the same app and during a changeover week.
2. Use a separate parser for each POS/report type. Convert each into the application's existing sales totals or daily item quantities before downstream calculations. Keep legacy rules, including its PLU and KDS rules, specific to the legacy parser.
3. For new-POS usage, locate the weekday headers, read the report's date range, select item totals, skip exact day-part breakdowns and category subtotals, and detect repeated item records. Validate daily sums against `Week to Date` where the report semantics allow it. Reject or flag unfamiliar layouts instead of silently importing zeros or doubling quantities.
4. Earlier proposal, superseded: map quantities by actual report date. The implemented workflow instead maps each quantity by weekday to the manager-selected Monday-to-Sunday production week, even when the report's dates differ.
5. Let the new-POS usage import discover menu names for the store's POS catalog. Preview new names and unmatched/ambiguous names before creating records or generating production. Reuse confirmed production-profile and alcohol-product mappings on subsequent imports.
6. Keep new-POS identities distinct from legacy PLUs. Prefer a stable text ID if any export supplies one. If names are the only available key, normalize case and surrounding/repeated whitespace for matching, preserve the displayed name, and require review when a name changes or is ambiguous. Do not automatically merge names by fuzzy similarity.
7. During a store's transition week, combine validated quantities from the two POS systems for the intended calendar dates **before** saving Weekly Production. Check overlap so the same day is not counted twice. The current save path replaces an existing generated week on reimport.
8. Earlier proposal: show an import preview with source POS, store, report dates, daily totals, item count, skipped day-part/subtotal rows, combined repeated rows, unmatched names, and mapping changes. Save provenance sufficient to diagnose which source report produced a period's results; exact schema and retention policy remain to be designed.

These are design proposals, not approved implementation details. In particular, the sample does not yet establish a reliable structural marker for every category row or repeated section.

## Reports and information to collect

### Highest priority

1. **New-POS weekly usage report for a completed week**, exported with its full date range visible. Include the export options or a screenshot of the report filters. This tests weekday mapping, section repetition, totals, and whether the format differs from the partial/current-week sample.
2. **The same usage report generated on a Monday**, even if it covers a partial week. This tests whether the weekday column order and selected-week dates change with the export day.
3. **New-POS sales report used for food/alcohol cost reporting**, showing gross and net sales by category, date range, discounts, refunds/voids, tax, and any service charges. A matching legacy report for the same date range would help reconcile meanings and totals.
4. **A new-POS item or menu export with any text-based item ID**, if the system offers one even though it has no numbered PLUs. A true master list is not required; an item-level sales detail or another export with a stable identifier would help protect mappings when display names change.
5. **An overlap period with both legacy and new POS data**, if one exists. Include the exact dates and which system was live for each day; this is needed to verify mixed-system weekly production and reporting without double counting.

### Also useful

- Another new-POS usage export from a different store, if its menu, categories, or report settings differ.
- An alcohol item-level sales/usage export, particularly for draught sizes, wine pours, bottles, modifiers, combos, and items with similar names.
- Examples of renamed items, duplicate display names in different categories, items with zero sales, and items sold through modifiers or bundles.
- An export showing negative quantities, refunds, voids, comps, or cancelled items, plus an explanation of how these should affect production and alcohol variance.
- The POS vendor's definitions of `Week to Date`, `Business Dates`, business-day cutoff, and the configured first day of its reporting week.
- A list of any rows or categories managers intentionally exclude from prep and alcohol variance, such as non-production modifiers, payment entries, tips, or gift cards. Do not infer exclusions solely from names.
- A legacy usage report and POS catalog export from the same store, to compare current PLU mappings with new text names.

Redacted exports are sufficient if they retain headers, representative row structure, dates, quantities, and example item names. Do not remove the rows that illustrate subtotals, day parts, repeated sections, or exceptions.

## Questions to settle before implementation

- Does the new POS provide a stable item identifier in any report or API, even if it does not call it a PLU? If not, can two distinct items share the same displayed name?
- Are the repeated current-week item rows intentional report groupings, and what distinguishes one grouping from another?
- Can the new POS export an explicit Monday-to-Sunday date range, and what determines the start day shown in the weekday columns? The two partial exports used Wednesday-to-Tuesday and Friday-to-Thursday respectively.
- Should a transition week combine sales and usage from both systems by actual business date, and which report is authoritative if dates overlap?
- Should zero-sale names discovered in a usage report enter the catalog automatically, or only after manager review?
- Which modifier, payment, and non-menu rows should be eligible for production or alcohol mappings?

## When work resumes

Read this file alongside `PROJECT_REFERENCE.md` and the v5.0.1 section of `RELEASE_HISTORY.md`. The implemented MICROS/SYMPHONY paths are complete in source. For the pending release, deploy the API and verify affected workflows before publishing the desktop installer. Later POS work includes mixed-source overlap handling and SYMPHONY sales-category parsing; inspect current import services, UI, API routes, and schema before extending them. Keep the project reference and user-facing guidance synchronized with actual behavior.
