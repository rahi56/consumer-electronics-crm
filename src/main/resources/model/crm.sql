SELECT id, name, model_barcode, active
FROM products
WHERE model_barcode = '8901234567890';
UPDATE products
SET active = TRUE
WHERE id = 1;