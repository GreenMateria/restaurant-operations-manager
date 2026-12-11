-- Apply to the store database before deploying the multi-ingredient desktop/API release.
BEGIN;

ALTER TABLE alcohol_sales_mappings
    DROP CONSTRAINT IF EXISTS alcohol_sales_mappings_location_pos_sku_key;
ALTER TABLE alcohol_sales_mappings
    DROP CONSTRAINT IF EXISTS alcohol_sales_mappings_pos_sku_key;
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'alcohol_sales_mappings'::regclass
          AND conname = 'alcohol_sales_mappings_location_pos_product_key'
    ) THEN
        ALTER TABLE alcohol_sales_mappings
            ADD CONSTRAINT alcohol_sales_mappings_location_pos_product_key
            UNIQUE (location_id, pos_sku, product_id);
    END IF;
END $$;

UPDATE schema_version SET version = GREATEST(version, 26);
COMMIT;

SELECT version AS schema_version FROM schema_version;
SELECT conname, pg_get_constraintdef(oid) AS definition
FROM pg_constraint
WHERE conrelid = 'alcohol_sales_mappings'::regclass
  AND contype = 'u';
