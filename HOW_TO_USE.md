# StoreOps Manager - Step By Step Manager Guide

_Updated for the v5.0.1 source. Desktop publication is pending confirmation._

This guide is written for someone who has not used StoreOps Manager before. Follow the steps in order. Do not skip ahead unless you already know that part of the workflow.

Screenshot placeholders are included throughout the guide. Add cropped screenshots under `docs/images/` using the filenames shown in each image link.

---

# Before You Start

## Open The Program

1. Click the Windows **Start** menu.
2. Search for **StoreOps Manager**.
3. Open the program.
4. If the Store Login window appears, enter the store username and password for this location.
5. Wait until the maximized main dashboard appears.

You should see the main dashboard with grouped cards for the main areas of the program.

![Main dashboard](docs/images/dashboard.png)

## Know The Main Buttons

The most common manager workflows are:

- **Food Department** - food count sheets, food counts, food valuation, and food order guide.
- **Alcohol Department** - alcohol count sheets, alcohol counts, alcohol invoices, alcohol order guide, and alcohol variance workflows.
- **Supplies Department** - supplies count sheets, supplies counts, supplies valuation, and supplies order guide.
- **Reporting** - invoice history, sales entry, and inventory valuation.
- **Production** - weekly production and prep sheets.
- **System** - backup, restore, API connection checks, and administrator tools.
- **POS Catalog / PLUs** - under Administration, choose **MICROS** for legacy PLUs or **SYMPHONY** for new POS item names. Both catalogs open inside the main window and support production-profile assignments. Alcohol mappings are maintained under **Alcohol Department -> Sales Mappings**.
- **SYMPHONY catalog** - use **Import / Discover** to review candidate names from a usage report and select the ones to add. Select an item and **Assign Profile** to reuse an existing production profile. Type part of a profile name in the picker to search. Use **Add** for names the report does not discover. Weekly Production imports mapped SYMPHONY quantities through **Import Usage Report**.

- **About** - version, database mode, signed-in store, and application scope.

The manager tested the unified Weekly Production workflow and the corrected invoice import in the dev app and reported both working properly. These instructions describe the pending v5.0.1 desktop update; installed v5.0.0 workstations will not show every screen described here.

## Important Safety Rules

1. Do not delete counts unless you are sure they are wrong and incomplete.
2. Do not restore a database unless you are sure the backup is the correct one.
3. Do not upload to cloud unless you are sure this PC has the correct data.
4. If something looks wrong, stop and ask before saving over existing work.

---

# FOOD Section

Use this section for regular food inventory work.

The normal food workflow is:

```text
Check products
-> Print count sheet
-> Count inventory
-> Enter count
-> Complete count
-> Enter invoices
-> Generate valuation or order guide
```

## FOOD 1 - Check Or Add Food Products

Use this when a food item is missing, named wrong, or has the wrong category.

1. From the dashboard, click **Food Department**.
2. Open the food product list or product management screen.
3. Click in the search box.
4. Search by SKU or product description.
5. Find the product in the table.

You should see the product row with its SKU, description, category, unit, pack size, and active status.

![Food product list](docs/images/food-product-list.png)

If the product already exists:

1. Select the product row.
2. Click **Edit**.
3. Check the description, category, reporting category, unit, pack size, and conversion factor.
4. Fix anything that is wrong.
5. Click **Save**.

If the product does not exist:

1. Click **Add Product**.
2. Enter the supplier SKU.
3. Enter a clear product description.
4. Choose the correct category.
5. Choose the correct reporting category, usually **FOOD**.
6. Enter the unit and pack information.
7. Click **Save**.

Before moving on, search for the product again and confirm it now appears correctly.

## FOOD 2 - Add A Food Product To The Count Sheet

Use this when a product exists but does not appear on the printed food count sheet.

1. From **Food Department**, open the count template screen.
2. Select the food count template.
3. Look through the sections to find where the item belongs.
4. Click **Add Product** or the equivalent add button.
5. Search for the product.
6. Select the product.
7. Choose the count unit that managers will physically count.
8. Set the section name if needed.
9. Set the display name if the printed name should be simpler.
10. Save the template line.
11. Save the template.

You should now see the product in the template list.

![Food count template](docs/images/food-count-template.png)

Important: if you already started a count before adding this item, the item will not automatically appear in that already-started count. In the upcoming update, open the incomplete count and click **Synchronize with Template** after updating the template. The app adds missing products at zero quantity and lists them for review. Existing saved quantities and unsaved entries are preserved; enter the new quantities and click **Save Quantities**. Repeating synchronization does not add duplicates. This applies to Food, Alcohol, and Supplies counts; completed counts cannot be synchronized. The updated desktop and API are required.

## FOOD 3 - Print The Food Count Sheet

Use this before physically counting inventory.

1. From **Food Department**, open the food count area.
2. Select the food count template.
3. Choose **Print Count Sheet** or **Preview Count Sheet**.
4. Look through the preview.
5. Confirm the sections are in the correct order.
6. Confirm the products you need are on the sheet.
7. Print the count sheet.

You should have a paper count sheet grouped by section.

![Food count sheet preview](docs/images/print-count-sheet.png)

## FOOD 4 - Start A New Food Count

Use this after the physical count sheet has been printed or when you are ready to enter the count.

1. From **Food Department**, open the count entry screen.
2. Choose **New Count** or **Start Count**.
3. Select the food count template.
4. Enter the count date.
5. Enter the period start date.
6. Enter the period end date.
7. Click **Create** or **Start**.

You should now see a count entry screen with food products from the selected template.

![Start food count](docs/images/start-food-count.png)

Use the actual reporting period dates. Weekly reports depend on these dates.

## FOOD 5 - Enter Food Count Numbers

1. Open the active food count.
2. Start at the top of the paper count sheet.
3. Find the same item in the app.
4. Click the quantity field.
5. Type the counted quantity.
6. Move to the next item.
7. Continue until every counted item is entered.
8. Click **Save**.

After saving:

1. Scroll back through the count.
2. Look for blanks that should have numbers.
3. Look for numbers that seem much too high or too low.
4. Fix any mistakes.
5. Save again.

Do not mark the count complete until it has been checked.

While you type in an unfinished Food, Alcohol, or Supplies count, the program keeps an unsaved recovery draft on this PC. When reopening the same count, choose **Restore Draft** to review those entries, **Keep Draft** to leave the local copy for later, or **Discard Draft** only if it is no longer needed. Closing the prompt keeps the draft. A draft has not been saved to the Cloud count; use **Save Quantities** after reviewing it.

## FOOD 6 - Complete A Food Count

Complete the count only when you are finished entering and reviewing.

1. Open the count.
2. Review the count one final time.
3. Click **Mark Complete** or **Complete Count**.
4. Confirm the action if the program asks.

The count is now ready for valuation, cost reporting, and order guide generation.

## FOOD 7 - Generate Food Inventory Valuation

Use this to see the dollar value of a completed food inventory count.

1. From the dashboard, open **Reporting**.
2. Choose **Inventory Valuation**.
3. Select the completed food count.
4. Click **Generate**.
5. Review the item costs and category totals.
6. Print or save the report if needed.

![Food valuation](docs/images/food-valuation.png)

If a value looks wrong, check the product cost history and recent invoices.

## FOOD 8 - Generate The Food Order Guide

Use this after the opening and closing counts are complete.

1. Open **Food Department**.
2. Choose **Order Guide**.
3. Select the opening count.
4. Select the closing count.
5. Click **Generate**.

You should see food products grouped by the count template sections.

![Food order guide](docs/images/food-order-guide.png)

To fill out the order guide:

1. Review the opening quantity.
2. Review purchases.
3. Review the closing quantity.
4. Click into **Order 1** for the first order.
5. Type the quantity to order.
6. Click into **Order 2** for the second order if needed.
7. Type the second order quantity.
8. Review the case size.
9. Edit the **Case** column only if the ordering label should be clearer.
10. Print the order guide.

The printed order guide is designed to be compact and black-and-white.

---

# ALCOHOL Section

Use this section for beer, wine, liquor, draught, and import draught.

The normal alcohol workflow is:

```text
Check alcohol product profiles
-> Print alcohol count sheet
-> Count alcohol
-> Enter full units and weights or quantities
-> Complete count
-> Enter alcohol invoices
-> Generate alcohol valuation or order guide
```

## ALCOHOL 1 - Understand Alcohol Count Types

Alcohol items are counted in two main ways.

Weighted items:

- Liquor bottles
- Wine bottles
- Kegs
- Any item where partial containers are measured by weight

Each-count items:

- Bottled beer
- Cans
- Coolers
- Seltzers
- Any item counted as whole units

For weighted items, the program uses the product profile to calculate the decimal quantity from full units and partial weight.

## ALCOHOL 2 - Check An Alcohol Product Profile

Use this before counting if a bottle, keg, or alcohol item does not calculate correctly.

1. From the dashboard, click **Alcohol Department**.
2. Open the alcohol products or alcohol profile screen.
3. Search for the product.
4. Select the product.
5. Confirm the count method.
6. Confirm the tare weight.
7. Confirm the full content weight.
8. Confirm the container type.
9. Confirm the product is active.
10. Save if changes were made.

![Alcohol product profile](docs/images/alcohol-product-profile.png)

Managers should not type tare weight during every count. It should already be saved in the product profile.

## ALCOHOL 3 - Print The Alcohol Count Sheet

1. From **Alcohol Department**, open the alcohol count area.
2. Select the alcohol count template.
3. Choose **Preview Count Sheet** or **Print Count Sheet**.
4. Review the sections:
   - Beer
   - Wine
   - Liquor
   - Draught
   - Import Draught
5. Confirm weighted items show the right columns.
6. Confirm each-count items show the right quantity column.
7. Print the sheet.

![Alcohol count sheet](docs/images/alcohol-count-sheet.png)

## ALCOHOL 4 - Start A New Alcohol Count

1. From **Alcohol Department**, open count entry.
2. Choose **New Count** or **Start Count**.
3. Select the alcohol template.
4. Enter the count date.
5. Enter the period start date.
6. Enter the period end date.
7. Click **Create** or **Start**.

You should now see the alcohol count entry screen.

![Alcohol count](docs/images/alcohol-count.png)

## ALCOHOL 5 - Enter Alcohol Count Numbers

For bottled beer, cans, coolers, and other each-count items:

1. Find the item.
2. Click the quantity field.
3. Type the counted quantity.
4. Move to the next item.

For weighted items:

1. Find the item.
2. Enter the number of full units.
3. Enter the partial measured weight.
4. Check the calculated decimal quantity.
5. Move to the next item.

After entering all alcohol:

1. Save the count.
2. Review the total quantities.
3. Check anything that looks unusually high or low.
4. Correct mistakes.
5. Save again.

Alcohol count mistakes can create large cost percentage changes, so review carefully.

## ALCOHOL 6 - Complete The Alcohol Count

1. Open the alcohol count.
2. Review all sections.
3. Click **Mark Complete** or **Complete Count**.
4. Confirm if asked.

The count is now ready for alcohol valuation, weekly cost reporting, and order guide generation.

## ALCOHOL 7 - Enter An Alcohol Invoice

Alcohol invoices can include non-inventory charges such as HST, bottle deposits, keg deposits, and freight.

1. From the dashboard, open **Alcohol Department**.
2. Choose **Manual Invoice**.
3. Enter the supplier.
4. Enter the invoice number.
5. Enter the invoice date.
6. Add the alcohol merchandise lines.
7. For each line, enter quantity and cost.
8. Mark whether HST is included in the line total when needed.
9. Mark whether bottle deposit is included in the line total when needed.
10. Enter the exact paper HST total.
11. Enter the exact paper bottle deposit total.
12. Add any freight or other adjustments.
13. Compare the app total to the paper invoice total.
14. Save the invoice when the totals are correct.

![Alcohol manual invoice](docs/images/alcohol-manual-invoice.png)

Important: HST should match the paper invoice. Do not change HST just to make the invoice balance. The program is designed to reconcile remaining differences into merchandise categories.

## ALCOHOL 8 - Generate The Alcohol Order Guide

1. Open **Alcohol Department**.
2. Choose **Order Guide**.
3. Select the opening alcohol count.
4. Select the closing alcohol count.
5. Click **Generate**.
6. Review each alcohol section.
7. Enter **Order 1** quantities.
8. Enter **Order 2** quantities if needed.
9. Review case sizes.
10. Print the order guide.

![Alcohol order guide](docs/images/alcohol-order-guide.png)

## ALCOHOL 9 - Map POS Alcohol Items

Use Sales Mappings to connect sold POS alcohol items to the inventory product they consume. This is the setup step for alcohol variance reporting.

1. Open **Alcohol Department**.
2. Choose **Sales Mappings**, then **MICROS (PLU numbers)**.
3. Click **Add Mapping**.
4. Search the **POS Menu Item** dropdown and select the POS item.
5. Confirm the POS SKU / PLU and item name were filled in.
6. Select the alcohol inventory product.
7. Enter the quantity used per sale.
8. Choose the usage unit.
9. Save the mapping.

The legacy POS Menu Item dropdown uses the **MICROS** catalog under **Administration -> POS Catalog / PLUs**. If a PLU is missing, import or add it there first. MICROS catalog XLSX files use **column A for item names** and **column B for PLUs**. Production profile assignments are maintained there.

For a SYMPHONY item, choose **Alcohol Department -> Sales Mappings -> SYMPHONY (item names)**. This shows only SYMPHONY alcohol mappings. Click **Add Mapping**, choose the sold item name, then select its inventory product, quantity used per sale, and usage unit. Use **Add Missing Item Name** for an item absent from the list. To discover many names from a report, use **Administration -> POS Catalog / PLUs -> SYMPHONY -> Import / Discover** first.

The Sales Mappings list shows one row per sold beverage. Select the beverage and click **Edit Beverage Ingredients** (or double-click it) to see all inventory ingredients used by one sale. For a drink made with more than one alcohol product, click **Add Ingredient** in that editor. Add one row for each product, including its own amount and unit. For example, a drink can have one WINE row and one LIQUOR row. The product category is filled from the selected inventory product. **Edit Ingredient** and **Deactivate Ingredient** affect only the selected ingredient. The variance report applies the sold quantity to every active ingredient.

Catalog import skips rows between **KDS DNU.ESM** and **X41 Note.ESM**, regardless of their row numbers. **Delete KDS Items** uses the same headings to identify previously imported KDS PLUs and asks for confirmation before deleting them. If the KDS start heading is found without the end heading, cleanup refuses to delete items.

## ALCOHOL 10 - Alcohol Variance Report

1. Open **Alcohol Department** -> **Variance Report**.
2. Choose completed opening and closing alcohol counts for the period.
3. Select **All Alcohol** or an individual category.
4. Click **Choose POS Usage Report** and select the sales mix `.xlsx` file for the same period. You can select the same file used by Production; importing it in Production first is not required.
5. Click **Generate** and review Actual Usage, Sold Usage, Variance, and Variance $.

Actual usage is opening inventory plus period purchases minus closing inventory. Sold usage uses weekly quantities from the selected report and active Alcohol Sales Mappings, with bottle/keg portion conversion where configured. Variance is actual usage minus sold usage; positive values display red and negative values display green. Variance dollars use the closing count's valuation average cost.

For MICROS reports, Alcohol reads its mapped PLUs throughout the report, including wine rows inside the section Production excludes. For a SYMPHONY weekday workbook, assign its item names under **Alcohol Department -> Sales Mappings -> SYMPHONY** first; Alcohol Variance uses those name mappings and does not require a production profile. Review the selected report's dates against the count period. Validate a completed SYMPHONY alcohol week in the TEST store before live use.

Mapped products keep their Sales Mapping category even when sold usage is zero. For example, mapped wines remain under WINE regardless of RED/WHITE count-sheet sections. Products without an active mapping fall back to their count-sheet section.

---

# SUPPLIES Section

Use this section for paper, take out, cleaning, dishwashing, guest supplies, and other supplies.

The normal supplies workflow is:

```text
Check supplies products
-> Print supplies count sheet
-> Count supplies
-> Enter count
-> Complete count
-> Enter invoices
-> Generate supplies valuation or order guide
```

## SUPPLIES 1 - Check Or Add Supplies Products

1. From the dashboard, click **Supplies Department**.
2. Open the supplies product list.
3. Search by SKU or description.
4. Select the product if it exists.
5. Confirm the reporting category:
   - PAPER
   - TAKE OUT
   - CLEANING
   - DISHWASHING
   - GUEST SUPPLIES
   - OTHER
6. Edit and save if needed.

![Supplies product list](docs/images/supplies-product-list.png)

If the product is missing:

1. Click **Add Product**.
2. Enter SKU, description, category, unit, and pack information.
3. Choose the correct supplies reporting category.
4. Click **Save**.

## SUPPLIES 2 - Add A Supplies Product To The Count Sheet

1. From **Supplies Department**, open the count template screen.
2. Select the supplies template.
3. Click **Add Product**.
4. Search for the supply item.
5. Select it.
6. Choose the count unit.
7. Choose the section.
8. Save the template line.
9. Save the template.

For a takeout container sold as one case of lids and bottoms, edit its Supplies count-template line and select **Count bottom and lid sleeves separately**. Keep the count unit as **SLEEVE** and the existing conversion that makes total sleeves count toward valuation. On the order guide, set the Case description to something clear such as **3 bottom + 3 lid sleeves**. A previously saved total cannot be divided into components automatically; enter both sleeve counts on the next count.

![Supplies count template](docs/images/supplies-count-template.png)

## SUPPLIES 3 - Print The Supplies Count Sheet

1. Open **Supplies Department**.
2. Open the supplies count area.
3. Select the supplies template.
4. Choose **Preview Count Sheet** or **Print Count Sheet**.
5. Confirm all sections and products are shown.
6. Print.

![Supplies count sheet](docs/images/supplies-count-sheet.png)

## SUPPLIES 4 - Start And Enter A Supplies Count

1. Open the supplies count entry screen.
2. Choose **New Count** or **Start Count**.
3. Select the supplies template.
4. Enter count date.
5. Enter period start date.
6. Enter period end date.
7. Start the count.
8. Enter counted quantities from the paper count sheet.
   For a paired packaging item, enter **Bottom** and **Lid** sleeves separately. The screen adds them for the existing total quantity; enter 0 explicitly when one side is empty.
9. Save.
10. Review for blanks or mistakes.
11. Save again if changes were made.
12. Mark complete.

![Supplies count entry](docs/images/supplies-count-entry.png)

## SUPPLIES 5 - Generate The Supplies Order Guide

1. Open **Supplies Department**.
2. Choose **Order Guide**.
3. Select the opening supplies count.
4. Select the closing supplies count.
5. Click **Generate**.
6. Enter order quantities.
7. Print the guide.

For paired packaging, **Bottom / Lid sleeves** shows the two closing counts. For example, `2 / 4` means two bottom sleeves and four lid sleeves even though the total count is six. Blank means no separate breakdown was recorded for that historical count.

![Supplies order guide](docs/images/supplies-order-guide.png)

Supplies are usually compared against total revenue in reporting.

---

# Purchasing Workflows

Use the department menus for food, alcohol, and supplies invoices. Invoices keep product costs current.

## PURCHASING 1 - Import An Invoice CSV

1. From the dashboard, click **Food Department**.
2. Click **Import Invoice**.
3. Select a finalized **InvoicesList.csv** export for one invoice. The older **LineItemList.csv** layout also remains supported. Other supplier CSV layouts and delivery-order CSV files are not supported by this parser.
4. Wait for the invoice preview to load.
5. Review the imported merchandise subtotal.
6. Confirm delivered quantities and line totals; zero-quantity, zero-value items are skipped, and weighted item costs use the supplier's billed line total.
7. Check the supplier name on the paper invoice; you will enter it when saving.
8. Scroll through the invoice lines.

If a billed CSV row shows **0** received cases or splits, the app pauses and shows the item, CSV row, and billed amount. Check the paper invoice, enter the actual received quantity, and continue. InvoicesList may suggest its original ordered quantity, but you must verify it before accepting. The billed line total stays unchanged. Cancel stops the import without saving any of its lines. For other import errors, click **Copy Error Details** and share the copied text for diagnosis.

InvoicesList pre-fills the invoice number, date, item tax, and original grand total in the save dialog. Check those values against the paper invoice. Shipping and other charges are not identified by this CSV and must still be entered manually so the invoice balances. The **Billed Weight** column shows the supplier's weight for reference; inventory quantity conversion still uses product setup.

Catch-weight line totals come from the supplier CSV automatically, even when cases have different prices. If the imported total matches the paper invoice, no case-price entry is needed. If a line differs, select it and click **Enter Case Prices**. Enter the billed amount printed for each case. The dialog shows their total next to the imported line amount. Click **Apply Case Prices** to use the exact sum as **Extended Cost** and its average as **Case Cost**, then compare **Current Merchandise** with the paper invoice. If the CSV lists the cases on separate rows, select and correct each row as needed. The individual case amounts are used to calculate the line total; the saved invoice retains the combined line and its total, while the paper invoice retains the per-case detail.

![Import invoice](docs/images/import-invoice.png)

If every line is matched:

1. Compare the merchandise subtotal to the paper invoice merchandise. Pack sizes and quantity conversions come from product setup; verify setup for new products.
2. Review the category breakdown.
3. Click **Save Invoice**.

In the save dialog, select an existing supplier name or type a new one, then verify the invoice number, invoice date, HST, and **Paper Invoice Grand Total** against the paper copy. InvoicesList pre-fills the invoice details; LineItemList requires manual entry. Enter shipping and any other charges from the paper invoice. The calculated grand total is merchandise plus those adjustments. Save is enabled only when the supplier is entered and the difference is zero. The InvoicesList billed weight is shown for reference and does not yet replace product-based inventory quantity conversion.

After importing a finalized invoice CSV, the app checks for notable item price increases against purchases in the previous four weeks and immediately shows flagged items for review. For LineItemList files without an invoice date or number, enter those details from the paper invoice when prompted; they carry into the save dialog. A small **▲ Increase** marker and Review button remain on the entry screen. If the invoice lines or reconciliation details change, Save checks again and asks for review only when the flagged prices differ. For products without a purchase in the last four weeks, the latest purchase within 180 days is used and labelled as such. Credits are ignored. The Invoice History report is unchanged.

The preview labels mean:

- **Imported Merchandise**: original sum of billed line totals from the finalized CSV, excluding tax and shipping.
- **Current Merchandise**: sum of the current preview lines after any edits.
- **Edits to Merchandise**: current merchandise minus imported merchandise. This is informational, not an invoice balance warning.

The actual balance check is in the save dialog: **merchandise + shipping + HST + other adjustments = paper grand total**. Do not add an adjustment just to clear an informational preview change.

Example validated on October 8, 2026: merchandise **$4,843.04**, shipping **$25.50**, and HST **$46.14** balance to the paper grand total **$4,914.68**. The finalized export already excludes the undelivered peppers from the imported lines and supplies the weighted beef's **$91.56** billed cost without an override.

Unit costing uses the product's saved conversion factor. For example, one case containing 30 lb and costing $90 yields $3/lb. For variable-weight products, the full billed cost is accurate, but the converted quantity and cost per lb/kg use the configured amount rather than actual delivered weight. Small weight differences can therefore produce small usage/valuation variances. Review product setup if those differences become significant.

If there are unknown SKUs:

1. Click **Save Invoice** and enter the supplier and paper-invoice details in the reconciliation dialog.
2. Search for the matching product in each unknown-SKU mapping dialog, or create a new product when needed.
3. Click **Map SKU** to link the supplier SKU to the selected product. The new alias records the supplier name entered during reconciliation.
4. Continue until all unknown SKUs are mapped, then save the invoice.

## PURCHASING 2 - Enter A Manual Invoice

1. From the dashboard, click the matching department: **Food Department**, **Alcohol Department**, or **Supplies Department**.
2. Choose **Manual Invoice**.
3. Select an existing supplier or type a new supplier name.
4. Enter the invoice number.
5. Enter the invoice date.
6. Click **Add Line**.
7. Search for the product.
8. Select the product.
9. Enter the quantity.
10. Enter the cost.
11. Save the line.
12. Repeat for each invoice line.
13. Add freight, HST, deposits, or other adjustments if needed.
14. Compare totals to the paper invoice.
15. Click **Save Invoice**.

The manual invoice screens use the same price increase review described above. If a price is flagged, review the comparison or choose **Save Anyway** when the paper invoice is correct.

![Manual invoice](docs/images/manual-invoice.png)

## PURCHASING 3 - Check Invoice History

1. From the dashboard, open **Reporting**.
2. Click **Invoice History**.
3. Use the **Supplier** dropdown to choose a supplier, or leave **All Suppliers** selected to see every invoice.
4. Select an invoice from the filtered list.
5. Review its line items and category breakdown or adjustments.

![Invoice history](docs/images/invoice-history.png)

Only delete an invoice if you are sure it should not be in the system.

---

# Weekly Cost Report Section

Use this after counts, invoices, and sales are entered.

## REPORT 1 - Generate A Weekly Cost Report

1. From the dashboard, open **Reporting**.
2. Choose **Inventory Valuation**, then open the **Weekly Cost Report** tab.
3. Select opening and closing counts from the same department.
4. Click **Generate Cost Report**.

![Weekly cost report](docs/images/weekly-cost-report.png)

Review:

1. Compare the chart bars for food or alcohol categories. Each bar is inventory usage as a percentage of that category's net sales.
2. Read the report below the chart for exact gross sales, net sales, usage, and cost percentages. Supplies remain in the text report.
3. If a category has no positive net sales, the chart omits its bar and shows a note; check the text report for its figures.

If the report looks wrong, check the counts, dates, sales, invoices, duplicate invoices, and product categories.

---

# GENERATING A PRODUCTION WEEK

Use this section to create weekly prep sheets from the POS usage report.

The normal production workflow is:

```text
Open Weekly Production
-> Import POS usage report
-> Generate the week
-> Review the seven dated production days
-> Enter overrides
-> Save overrides
-> Preview prep sheets
-> Print prep sheets
```

## PRODUCTION 1 - Open Weekly Production

1. From the dashboard, click **Production**.
2. Click **Weekly Production**.
3. Wait for the weekly production screen to load.

You should see a week selector, import controls, day tabs, and a production table.

![Weekly production](docs/images/weekly-production.png)

## PRODUCTION 2 - Import The POS Usage Report

1. Select the Monday that starts the production week in **Week start date**.
2. Click **Import Usage Report** and choose the POS usage `.xlsx` file.
3. Wait for the program to finish processing.

The program uses POS menu items and production profiles to turn sales into prep quantities.
The import detects legacy and new POS usage reports from the workbook. For a new POS report, the selected Monday starts the saved Monday-to-Sunday production week. Quantities are matched by weekday even if the report's seven-day period starts on another day. Mismatched totals on mapped production items stop the import before saving. Unmapped items do not contribute to prep quantities.
The separate **Preview New POS Report** button was removed. The importer reads the top selected-week table and ignores the following previous-eight-weeks average table. Repeated item rows within the selected week are added together by day. Items with a daily/Week to Date mismatch are excluded from prep quantities; a mapped item's mismatch stops the import and its name appears in the error. New POS catalog discovery and profile assignment remain under **POS Catalog / PLUs**.

![POS usage import](docs/images/pos-usage-import.png)

## PRODUCTION 3 - Select Or Confirm The Week

1. Look at the selected week.
2. Confirm the week start and end dates are correct.
3. If the wrong week is selected, choose the correct week from the week selector.

Do not print prep sheets until the correct week is selected.

## PRODUCTION 4 - Review Each Day

1. Click the first dated day tab.
2. Review the production rows.
3. Click **Tuesday**.
4. Review the production rows.
5. Continue through Wednesday, Thursday, Friday, Saturday, and Sunday.

For each day, check:

1. Items are assigned to the correct station.
2. Generated PAR values look reasonable.
3. Fixed prep items are present if needed.
4. Items that need manager judgment are reviewed.

![Production day tabs](docs/images/production-day-tabs.png)

## PRODUCTION 5 - Use Include All Active Production Items

Use **Include all active production items** when you want the sheet to show active prep items even if the import did not generate a quantity.

1. Check the **Include all active production items** option.
2. Wait for the table to refresh.
3. Review the added rows.
4. Leave it checked if those items should print.

This is useful for fixed daily prep items that still need to appear on the prep sheet.

## PRODUCTION 6 - Enter Override PAR Values

Use overrides when the generated number is not what the kitchen should prep.

1. Select the correct day tab.
2. Find the item.
3. Click the **Override PAR** field.
4. Type the manager-approved number.
5. Press Enter or click away from the field.
6. Repeat for other items.

The final prep amount uses the override when one is entered. If there is no override, it uses the generated amount.

![Production overrides](docs/images/production-overrides.png)

## PRODUCTION 7 - Save Overrides

1. After entering overrides, click **Save Overrides**.
2. Wait for the save to finish.
3. If the program shows a message, read it before continuing.

Do not print until overrides have been saved.

## PRODUCTION 8 - Preview A Prep Sheet

1. Find the prep sheet selector.
2. Choose the prep sheet you want:
   - Main Line
   - Pizza Salad
   - Any other configured prep sheet
3. Click **Preview Prep Sheet**.
4. Review the preview.

Check that:

1. The correct day is shown.
2. The correct prep sheet is shown.
3. Station headers are present.
4. Items are readable.
5. The right side of the sheet is not clipped.

![Prep sheet preview](docs/images/prep-sheet-preview.png)

## PRODUCTION 9 - Print Prep Sheets

1. Confirm the preview looks correct.
2. Click **Print Prep Sheet**.
3. Choose the printer.
4. Print the sheet.
5. Repeat for the other days or prep sheets needed.

Prep sheets include:

- Item
- Unit
- Shelf life
- Day
- Count
- To Do
- Initial

## PRODUCTION 10 - Use Freezer Pull

Freezer Pull is separate from Weekly Production.

1. From the dashboard, click **Production**.
2. Click **Freezer Pull**.
3. Enter quantities for Monday through Sunday.
4. Review the weekly total.
5. Save.
6. Print when ready.

![Freezer Pull](docs/images/freezer-pull.png)

Do not combine Freezer Pull with normal weekly production prep sheets.

---

# Labour Management

## Schedule Generator Draft Preview

The Schedule Generator card is hidden for the pending stable release while manager review continues. To use this development prototype later, restore its commented card in `MainView.showLabourMenu()`. Then open **Labour Management -> Schedule Generator — Draft**. Choose a completed Monday-to-Sunday **Service by Weekday** workbook and the matching **Hourly Sales by Day of Week** workbook, then choose the Monday for the week you want to schedule and click **Generate Draft**. The screen checks matching dates and location, reconciles daily check-spend totals with food and alcohol sales, and shows daily demand, hourly food/alcohol sales, Pulse-based hourly BOH/FOH demand, and anonymous suggested shifts with start and end times. The sample reports for November 9–15 reconcile at 733 checks, 1,508 guests, and $40,548.57 in net sales.

The model was calibrated once from the supplied September 8–November 15, 2026 HOH ESM and Stage ESM Pulse exports. Future weekly use needs only the two spreadsheets. The draft blends the imported week's total guests (70%) with the historical weekday guest volume (30%), then distributes them by the historical hourly pattern with a 25% adjustment from imported hourly sales. These two percentages are editable trial assumptions. Hour-specific guest rules estimate BOH and FOH demand hours. Dinner host and dishwasher triggers are editable, and the usual staffing is shown alongside the suggestion. Bartender coverage runs from 3 pm to close. Suggested shifts cover the hourly headcounts, with lunch blocks and dinner shifts of at least three hours.

The generator opens in a resizable window. **Schedule** opens first with seven day buttons showing shift counts; select a day to review shifts grouped by department and role. Choose which Labour Setup BOH positions correspond to generated Cook and Dishwasher roles if the suggested matches are blank. One existing cook slot at lunch and one at dinner are labeled Pizza Salad; only flagged employees can fill them. One qualified opening cook starts at 9 a.m. each day for preparation before 11 a.m. service. Pizza Salad starts at 10:30 a.m. for 11 a.m. service and hands off at 5 p.m., following sheet45 of the supplied BOH schedule. These starts add scheduled preparation time without increasing service headcount. The Schedule table shows both shift Start and Service time. BOH slots show proposed employee names or an Unassigned reason; FOH names remain pending. Select a BOH row to use **Assign Employee** or **Leave Unassigned**. Add, edit, and remove actions remain available for shifts. Changing shifts, regenerating, or refreshing the BOH team recalculates assignments and replaces manual names. **Coverage** has a day selector and separate FOH/BOH line charts comparing estimated demand, suggested staff, and usual staff by hour; expand **Show hourly details** to see exact counts. **Budget** shows proposed service hours by role and total scheduled hours including opening prep; reference targets are available in its details panel. Wage cost cannot be calculated accurately until individual wages and complete paid shift times are modeled. **Source Reports** holds the imported daily and hourly figures. Planning settings are collapsed above the tabs. The draft does not save or publish shifts. Closing time, breaks, approval, and printing remain future work. The Pulse calibration came from one location and 69 days; its accuracy was checked against later Pulse demand rows, but the conversion from weekly spreadsheets to hourly guest forecasts has only one matching week available for review.

See `docs/SCHEDULE_GENERATOR_DRAFT.md` for the calculation and validation details.

**Current status (November 19, 2026):** This module is an unfinished dev prototype. The manager confirmed that the two reports import, the charts display, and the revised layout is clear. Staffing recommendations still need validation. Resume with the handoff checklist in `docs/SCHEDULE_GENERATOR_DRAFT.md`. No schedule generated here is ready for store use.

## Labour Setup

Use Labour Setup to maintain the employee and position information used by the labour screens.

1. From the dashboard, click **Labour Management**.
2. Click **Labour Setup**.
3. Enter the Labour Setup password if asked.
4. If this is the first Labour Setup login for this store, enter the temporary password and then create a new Labour Setup password when prompted.
5. Set up positions, hourly wages, labour groups, tip-pool eligibility, uniform-deduction applicability, and active employees. The Employees screen opens on the Active tab; use Inactive to find former employees and edit one to reactivate them.
6. Save changes.

In the development app, each employee editor has a **Primary position** and an optional **Second position** within the same labour group. The Monday–Sunday availability grid has **All day**, **Evening**, and **Unavailable** choices; leave a row blank when availability is unknown. **All days available** fills the week, and **Clear days** returns it to unknown. Enter one 24-hour evening start time for Evening days. Check **Experienced to open**, **Experienced to close**, **Can work a split shift**, and **Pizza Salad eligible** only where appropriate. The draft permits two nonoverlapping same-day shifts for split-shift employees, including back-to-back shifts. The primary position continues to be used by existing Labour Hours and pay records. The second position and new flags require the pending schema 28 migration and API update before normal Cloud testing.

## Labour Hours

Use Labour Hours for manual employee hour entry.

1. From **Labour Management**, click **Labour Hours**.
2. Select an existing saved week or click **New Week**.
3. Enter Shift 1 and Shift 2 hours for each employee from Monday through Sunday.
4. Save the week.

Unsaved Labour Hours are also kept as a local recovery draft for the same store and week. On reopening, **Restore Draft** puts those entries back on screen, **Keep Draft** leaves the copy for later, and **Discard Draft** deletes it. Closing the prompt keeps the draft. Review restored hours and save the week to send them to the Cloud.

## Daily Labour Cost

Use Daily Labour Cost to enter daily net sales and review labour cost percentages.

1. From **Labour Management**, click **Daily Labour Cost**.
2. Select the start and end date for the week.
3. Enter net sales for each day.
4. Review BOH labour dollars, FOH labour dollars, BOH labour percent, FOH labour percent, total labour percent, and the weekly total row.

## Tip Pool

Use Tip Pool to enter the daily tip-out pool and review employee tip allocations.

In the upcoming conflict-protection update, Labour Hours, Save Net Sales, and Save Tip Pool block outdated saves when another manager changed the same data. Your entries remain on screen so you can review or copy them before using **Load Week** to reload; reloading asks you to discard unsaved changes. Re-enter your changes against the latest data. There is no automatic merge. Labour Hours saves the whole week together; Net Sales and Tip Pool save changed dates individually, so earlier dates may have saved before a later conflict.

Save Tip Pool updates only the pool amounts. Save Net Sales in Daily Labour Cost updates only net sales. Neither action changes saved labour hours. Save your entries, then reload Tip Pool Breakdown to see current payouts. These protections require the updated desktop and API; coordinate the API deployment with upgrades on all workstations. After the conflict-protection API deployment, older desktops cannot save Labour data until updated.

1. From **Labour Management**, click **Tip Pool**.
2. Select the start and end date for the week.
3. Enter each day's tip-out pool amount in the Tip entry field.
4. Review eligible employee hours, calculated tips, and weekly totals.
5. Save the week.

## Tip Pool Breakdown

Use Tip Pool Breakdown to review payout totals for a date range.

1. From **Labour Management**, click **Tip Pool Breakdown**.
2. Select the start and end date.
3. Review employee hours, gross tip amount, per-worked-day uniform deduction, and net payout.
4. Net payout is rounded to the nearest nickel for Canadian cash payout handling.
5. Click **Print** to print the payout report.

---

# Backup And API Mode

Most managers will not use this often, but they should understand the basics.

For normal daily use on the configured work PCs, the program should run in **Cloud API mode**. Normal saves go through the API to the shared AWS RDS PostgreSQL database, so separate PCs use the same current data without storing PostgreSQL credentials on the workstations.

When Store Login is enabled, each location signs in before the dashboard opens. This keeps normal Food, Alcohol, Supplies, Production, Reporting/Sales, purchasing, and Labour data scoped to the signed-in store.

To switch stores without closing the program, click **Switch Store** in the left sidebar, confirm the prompt, and sign in with the other store credentials.

## Local Backup

1. Open **System**.
2. Enter the administrator password if asked.
3. Click **Create Backup File**.
4. Choose where to save the backup.
5. Confirm the backup completed.

When the app is in API mode, Backup first downloads a fresh cloud snapshot into the local SQLite backup file, then copies that file to the selected backup location.

## API Connection Check

1. Open **System**.
2. Click **Test API Connection**.
3. Confirm the connection succeeds before continuing cloud-backed work.

Users may need to reopen a screen to see changes saved from another PC. Avoid editing the same record on two PCs at the same time.

## Check For Updates

1. Open **System**.
2. Click **Check for Updates**.
3. If a newer version is available, choose whether to download and install it.

When a release includes a checksum file, the app verifies the downloaded installer before offering to launch it.

## Passwords

The System screen and Labour Setup screen can use different passwords.

In normal Cloud API mode, these passwords belong to the signed-in store and work from any workstation after that store signs in.

Use **System -> Change Administrator Password** to change the password for backup, restore, update checks, API checks, and other system tools.

Use **System -> Change Labour Setup Password** to change the password for Labour Setup.

When a store has no Labour Setup password saved yet, the first Labour Setup login uses the temporary password `LabourSetup!` and then requires a new Labour Setup password before opening the setup screen.

## Cloud Snapshot Download

Use this only when an administrator needs to refresh the local SQLite backup snapshot from the cloud database.

1. Open **System**.
2. Enter the system password if asked.
3. Click **Download Cloud Snapshot**.
4. Restart the program only if prompted.

![System database sync](docs/images/system-database-sync.png)

Restoring a local backup only affects the local SQLite snapshot. It does not replace the cloud database.

---

# Quick Troubleshooting

## A Product Is Missing From A Count

1. Check if the product exists.
2. Check if the product is active.
3. Check if the product is on the correct count template.
4. If the count was already started, delete the incomplete count and start it again after fixing the template.

## An Invoice Line Is Unknown

1. Search for the correct product.
2. Link the supplier SKU to that product.
3. Save the alias.
4. Confirm the line is now matched.

## A Cost Report Looks Wrong

1. Check opening count.
2. Check closing count.
3. Check count period dates.
4. Check sales period.
5. Check missing invoices.
6. Check duplicate invoices.
7. Check product reporting categories.

## The API Connection Is Not Working

1. Open **System**.
2. Click **Test API Connection**.
3. Confirm the workstation has internet access.
4. Reopen the screen you were using after the connection returns.

If the API remains unavailable, use the most recent local backup snapshot for emergency review only and avoid entering new cloud data until the connection is restored.
