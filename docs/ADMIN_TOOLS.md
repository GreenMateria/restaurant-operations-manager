# StoreOps Admin Tools

For the current technical architecture, schema, API, and infrastructure/recovery reference, see [PROJECT_REFERENCE.md](../PROJECT_REFERENCE.md). This guide covers operating the launcher.

Double-click **Admin Tools.cmd** in the project folder to open the Windows launcher.
Desktop installer publishing remains in `Release.ps1`, unchanged.

Click **Guide: what to do and when** for a scrollable in-app checklist covering desktop releases, API deployment, database changes, new/existing stores, credentials, and finishing tasks. Its text is maintained in `docs/ADMIN_QUICK_GUIDE.txt`.

## Everyday tasks

- **Deploy API (usual update)** builds and tests the API, then deploys using the existing `api/samconfig.toml`. Review deployment prompts in the task window.
- **Refresh stores** loads stores from AWS. Select a store by its name and code; the launcher supplies its numeric ID automatically.
- **Add a new store** asks for its code, name, and login username. The task window asks for the RDS administrator password and the new store password. Existing codes cannot be overwritten through this action.
- **Edit selected store** opens a form populated with the current details.
- **Reset selected store password** uses the selected store's existing details and asks for passwords in the task window. This resets the store login password, not the System or Labour Setup protected password.
- **Copy setup to selected store** lets you choose a source store by name. The launcher requires an empty target store, preserving existing setup entries. The script still requires typing COPY before proceeding. Operational history is not copied.
- **AWS infrastructure status** shows managed stack status, termination protection, and operational alarm states.

Each action opens an interactive PowerShell task window. Read the result there and close it when finished. Only one task can run from the launcher at a time. Refresh stores after adding or editing a store.

## Settings and history

Settings include the stack, AWS region, administrator username, and AWS/PostgreSQL tool paths. They are saved in the ignored `.admin/settings.json` folder within this checkout. Previous settings files are retained when you save changes. Activity entries append to `.admin/activity.txt`; the launcher displays the latest 100 entries without deleting older ones.

Passwords are prompted in the task window and are not saved by the launcher. It uses your existing AWS CLI sign-in and SAM configuration. The deployment scripts still require their usual prerequisites: AWS CLI, SAM CLI, Maven/Java, and PostgreSQL command-line tools for store administration. Store administration currently uses the existing developer-machine RDS access path.

**API guided configuration** runs SAM's existing guided deployment workflow. Use it when deployment settings need changing; usual deployments reuse saved settings. Its stack/region settings come from SAM configuration, while the launcher Settings form controls store administration and infrastructure status.

## Advanced maintenance

For AWS resource changes, choose **Plan infrastructure changes**, run it, and review the proposed actions in the task window. Then choose **Apply reviewed infrastructure changes** and type APPLY. Plans and previous configurations are retained. The deployment guard refuses removals or replacements; the narrowly reviewed positive-to-positive RDS backup-retention change is allowed under a database stack policy that independently prohibits replacement/deletion. Infrastructure definitions and the account/region manifest live under `infra/`.

**Pending v5.0.1 release:** the manager ran the alcohol multi-ingredient schema migration on November 17 and confirmed SYMPHONY multi-ingredient saves in the dev app. Deploy the remaining pending API source before publishing the desktop installer. The count-template API fix changes `paired_packaging` writes from booleans to the integer values used by PostgreSQL; the desktop also includes the MICROS/SYMPHONY production workflow and other completed changes. After deployment, verify a food count-template add in the TEST store and a SYMPHONY alcohol variance report against a completed week. Then publish the desktop update with `Release.ps1` and install it on work PCs. The SYMPHONY catalog schema 25 was already applied. Historical Labour conflict-protection APIs were deployed October 24, 2026; those desktop changes remain included in the pending update.

Normal API updates still use **Deploy API (usual update)**. Their saved SAM configuration references the managed API secret, so you do not re-enter the application database password or API key. RDS administrator and store login passwords are still prompted for store administration.

The named maintenance picker exposes the existing schema migrations, RDS application-user maintenance, and legacy local password tools. These tasks do not run automatically during deployment. The store login schema foundation action can reset the selected store's login credentials; use it only for deliberate initial setup/repair. Legacy local password tools do not reset cloud store protected passwords.

For the new POS catalog, **New POS catalog schema (all stores)** under advanced maintenance applies schema 25 to the shared RDS database and prompts for the schema-capable RDS administrator password. The catalog remains store-scoped. The manager confirmed the catalog works from the dev desktop after the October 29 API deployment. This migration is a one-time action; do not run it for routine desktop builds.

For beverages with multiple alcohol ingredients, **Alcohol multi-ingredient schema (all stores)** under advanced maintenance applies schema 26 to the shared RDS database. It drops the old one-product-per-POS-item constraint and adds uniqueness by store, POS item, and inventory product. It preserves existing mappings and prompts for the schema-capable RDS administrator password. Run it once before trying to save a second ingredient through Cloud API mode; the task prints the resulting schema version and unique constraint for verification.

For Schedule Generator BOH profiles, **Labour multi-role schema (all stores)** under advanced maintenance applies schema 28 to the shared RDS database. It adds an optional second position, split-shift eligibility, and Pizza Salad eligibility without changing existing employee settings. Run it once before deploying the matching API source and testing these fields in Cloud mode. The action prompts for the schema-capable RDS administrator password and prints the resulting schema version and columns. This migration and API update are prepared in source but have not been run or deployed.

The October 29 migration initially timed out because the workstation public IP had changed. The managed network template was updated to the current single-address ingress rule and an infrastructure plan was applied. If a future direct RDS maintenance task times out, compare the workstation public IP with the RDS security group rule, then use the managed infrastructure Plan/Apply path to change the rule. Do not open PostgreSQL to all public IPs.

The original scripts remain available. Direct `Copy-LocationSetup.ps1` use retains its previous replacement behavior unless `-RequireEmptyTarget` is supplied. Direct `Set-LocationCredentials.ps1` retains its create-or-reset behavior unless `-CreateOnly` is supplied.

## Offline verification

Run `powershell.exe -NoProfile -STA -ExecutionPolicy Bypass -File scripts\Test-AdminLauncher.ps1` to check the launcher and script integration using local AWS/PostgreSQL test doubles. No deployment or live database changes occur.
