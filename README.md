# Compliance tool
![compliance tool logo](complianceTool/src/images/axer-splash.png)

### Screen shots
![mainview_shot](complianceTool/src/images/compliance_mainview.png)

## Features
- Invoicing
- Products and customers
- submission and reliability
- reconciliation
- setup and security
- Productivity

## Tech stack
- Java
- postgreSQL
- SQL lite

### Road map

Invoicing

- [ ] Invoices to businesses (with the buyer's TIN) and receipts to consumers
- [ ] Credit notes (returns and corrections) and debit notes, with a reason and an approval step
- [ ] A PDF or printed invoice that carries the URA fiscal number and QR code
- [ ] Send the invoice by email or WhatsApp

Products and customers

- [ ] A product register mapped to URA commodity codes, with a searchable picker, since a wrong code is a common rejection reason
- [ ] Tax category per item (standard, zero-rated, exempt)
- [ ] A customer register with TIN lookup, so a bad TIN is caught before you submit

Submission and reliability (the core of a compliance tool)

- [ ] A validation pass before sending, so you catch errors like wrong totals, missing buyer details, and rounding mismatches before URA rejects them
- [ ] URA's error codes translated into plain language ("this item has no commodity code")
- [ ] A queue with retry when the network or URA is down, and a "needs attention" list for permanently failed invoices
- [ ] Stock increase/decrease sync with EFRIS where it applies to the business

Reconciliation

- [ ] Compare your local records with what EFRIS has, and flag missing or mismatched invoices
- [ ] A daily check that nothing is stuck unsubmitted
- [ ] A VAT summary by period (output VAT, plus input VAT if you track purchases) to support the return

Setup and security

- [ ] Credentials, keys, and device details per business
- [ ] A test vs production switch, with a warning when credentials are about to expire
- [ ] Roles, plus an audit trail showing who created, cancelled, or resubmitted what
- [ ] Backups and long-term invoice storage (check the legal retention period)

Productivity

- [x] Bulk import of invoices and products from Excel/CSV, which is how most small businesses will get started
- [x] Recurring invoices
- [x] A compliance dashboard: % of invoices fiscalised, pending, failed, items missing codes

See [complianceTool/DATABASE_CONFIGURATION.md](complianceTool/DATABASE_CONFIGURATION.md)
for supported spreadsheet columns and draft-generation behavior.

# Shop pos
![shop pos logo](shop_pos/src/pic/splash.png)

### Screen shots
![shop shot](shop_pos/src/pic/shop_mainview.png)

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

### Screen shots
![restaurant shot](restaurant_pos/src/pic/restaurant_mainview.png)

## Features
- Taking orders
- Kitchen
- Payments
- menu and stock
- staff and customers
- reports and compliance
- hardware

## Tech stack
- Java
- postgreSQL
- SQL lite

###Road map

Taking orders

- [x] Item cards with prices, categories, search, and Dine-in / Take-away
- [x] Modifiers in the schema (choose your drink, extras), but no popup for them in the UI yet
- [ ] Free-text notes per item ("no onions")
- [ ] Delivery as a third order type
- [ ] Table service, which is the big one:
- [ ] A table map showing which tables are free or occupied
- [ ] Open tabs (keep adding to an order, pay at the end)
- [ ] Guest count
- [ ] Transfer or merge tables
- [ ] Mark an item "86'd" (sold out) so it greys out on the grid

Kitchen

- [ ] Kitchen order tickets (KOT) printed or sent to the kitchen when the order is placed
- [ ] Routing, so drinks go to the bar and food to the kitchen
- [ ] A kitchen display screen where order status goes New → Preparing → Ready → Served
- [ ] Course firing (starters first, mains later)

Payments

- [x] Cash, mobile money, and card buttons
- [x] Void and comp with a reason, needing manager approval
- [ ] Split the bill (equally, by item, or by guest)
- [ ] Tips and service charge
- [ ] A pre-bill, so the customer can check the bill before paying


Menu and stock

- [ ] Size variants (small/large), and time-based menus (breakfast vs lunch)
- [ ] Happy hour pricing
- [ ] Recipes that deduct ingredients when a dish is sold, plus waste tracking
- [ ] Food cost % per dish

Staff and customers

- [x] Cashier/admin roles and register open/close
- [ ] Waiter accounts, with orders and tips tracked per waiter
- [ ] Clock in/out
- [ ] Reservations
- [ ] Loyalty
- [ ] WhatsApp or QR-menu orders (WhatsApp ordering is common in Uganda)

Reports and compliance

- [x] EFRIS status per order, plus the admin dashboard design
- [ ] Sales by item/category/waiter/hour, average bill, covers (number of guests served), and food cost
- [ ] Credit notes for refunds and voids
