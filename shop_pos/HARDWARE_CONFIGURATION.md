# Barcode scanner and receipt printer

## Barcode scanners

Most USB scanners work in keyboard-wedge mode without extra drivers. Keep the
cashier window active and scan into the **Scan barcode or enter SKU** field;
the scanner's Enter suffix looks up the exact active product barcode or SKU and
adds it to the cart. Unknown codes are reported without changing the cart.

JavaPOS scanners are also supported when the hardware vendor's JavaPOS service
driver is installed. Configure the scanner's logical name with
`SHOP_POS_SCANNER` or `-Dshop.pos.scanner.logicalName=...`.

## Receipt printers

After a completed sale, the cashier can print the receipt. The Receipts
settings panel's automatic-print option is saved for the current user.

Without a JavaPOS printer configured, Shop POS uses the operating system's
print dialog. Set `SHOP_POS_SYSTEM_PRINTER` or
`-Dshop.pos.printer.name=...` to select an installed system printer by name
without showing the dialog.

For JavaPOS receipt printers, install the printer vendor's JavaPOS service
driver and register a logical printer name using `SHOP_POS_PRINTER` or
`-Dshop.pos.printer.logicalName=...`. The `javapos-1.14.3.jar` in `newLibs`
provides JavaPOS interfaces; it does not include vendor hardware drivers.

The JavaPOS registry can be provided through:

- `JPOS_REGISTRY_FILE` or `-Djpos.config.populatorFile=...`
- `JPOS_REG_POPULATOR_CLASS` or `-Djpos.config.regPopulatorClass=...`
  (use `jpos.config.simple.xml.SimpleXmlRegPopulator` for an XML registry)
- `JPOS_SERVICE_MANAGER_CLASS` or `-Djpos.config.serviceManagerClass=...`
  (usually `jpos.loader.simple.SimpleServiceManager`)

Logical names, service class names, and device properties are supplied by the
hardware vendor's JavaPOS configuration. Do not copy a generic registry entry
from another model; use the service driver documentation for the connected
device.
