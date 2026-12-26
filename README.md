# Compliance tool
![compliance tool logo](complianceTool/src/images/axer-splash.png)

## Features


## Tech stack
- Java
- postgreSQL
- SQL lite

# Shop pos
![shop pos logo](shop_pos/src/pic/splash.png)

## Features
- Selling
- Payments
- stock
- cash register
- compliance
- reports and admin
- hardware

## Tech stack
- Java
- postgreSQL
- SQL lite

## Roadmap

Selling

- [x] Barcode scan, name search, and 3*barcode for a quantity
- [x] Weighed items (kg), where the teller is asked for the weight
- [x] Line discounts (amount or %), plus hold/resume for a customer who forgot their wallet
- [x] Returns by receipt number, with the stock going back on the shelf
- [ ] Price override with manager approval
- [ ] Promotions (buy 2 get 1, % off a category)
- [ ] Loyalty points (the column exists, there's no UI yet)
- [ ] Gift cards
- [ ] Void sale with a reason

Payments

- [x] Cash with change, mobile money, card, split payments, and charge-to-account with a credit limit
- [ ] Real MTN MoMo / Airtel Money integration (auto-confirms payment instead of the teller typing a reference)
- [ ] Customer deposits

Stock

- [x] Every stock change is logged, with receive, adjust, damage, and a low-stock list
- [ ] Goods received notes and purchase orders to suppliers
- [ ] Stock take (count sheets)
- [ ] Batch and expiry dates, which matter a lot for food
- [ ] Barcode label printing

Cash and register

- [x] Open/close with a float, payouts/drops, and over/short at close
- [ ] Z-report printed on close (an end-of-shift summary)

Compliance

- [x] EFRIS status per sale, with a background retry queue (simulated for now)
- [ ] Real URA integration, credit notes for returns, and customer-TIN invoices for business buyers

Reports and admin

- [x] Today dashboard, sales list, staff roles, and business settings
- [ ] Profit margin reports (cost price is already stored), sales by category/cashier/hour, VAT report, and CSV export
- [ ] Audit log and manager PIN for sensitive actions

Hardware

- [x] Keyboard-style barcode scanners work, and receipts print through the system printer
- [ ] ESC/POS thermal printer and cash drawer kick
- [ ] Scale integration and a customer-facing display

# Restaurant pos
![restaurant pos logo](restaurant_pos/src/pic/splash.png)

## Features
- Selling
- Payments
- stock
- cash register
- compliance
- reports and admin
- hardware


## Tech stack
- Java
- postgreSQL
- SQL lite
