# FreshMart: Supermarket Billing and Inventory Management System

OOPS project. Java backend (no external libraries), HTML + CSS + JavaScript frontend.

## Features
- **Product categories**: add categories, each with its own GST rate.
- **Inventory**: add, edit and delete products; add stock when a delivery arrives; low-stock and near-expiry warnings.
- **Billing**: search products, build a bill, choose Cash / Card / UPI, print a receipt.
- **Multiple billing counters**: every counter has its own cashier and its own open bill. Add more counters any time.
- **Discounts**: product offers, automatic clearance discount near expiry, bulk-quantity discount, basket-value discount.
- **Sales reports**: dashboard (today, 7-day chart, sales by counter and category, top products, restock list), bill history, CSV export.
- Data is saved to `data/store.dat` after every change, so it survives restarts.

## Run it on your computer
You need **JDK 11 or newer** (check with `java -version` and `javac -version`).

| System | Steps |
|---|---|
| Windows | double-click `run.bat` (or run it in a terminal) |
| Linux / macOS | `chmod +x build.sh run.sh` then `./run.sh` |

Then open **http://localhost:8080**.
A ready-made `supermarket.jar` is included. `build.sh` / `build.bat` rebuild it after you change the code.
To use another port: `PORT=9000 ./run.sh` (Windows: `set PORT=9000` first).

## Deploy online (Docker)
```bash
docker build -t freshmart .
docker run -p 8080:8080 -v freshmart-data:/data freshmart
```
The `-v` part keeps your data when the container restarts.

**Render / Railway / Fly.io:** push this folder to a GitHub repository, create a new *Web Service* from it, and choose **Docker** as the environment. The platform sets the `PORT` variable and the app reads it automatically. Attach a persistent disk at `/data` if you want data to survive redeploys.

**College server / VPS:** copy the folder, run `./build.sh`, then `nohup java -jar supermarket.jar &`.

## Project structure
```
src/com/supermarket/
  model/      Product (abstract), PackagedProduct, PerishableProduct, BillItem, Bill, Counter
  discount/   ItemDiscountRule + BillDiscountRule (interfaces) and their rule classes
  service/    Store (data + saving), InventoryService, BillingService, ReportService
  exception/  InsufficientStockException
  util/       Json (small JSON reader/writer)
  server/     ApiServer (REST API + serves the web folder)
web/          index.html, css/style.css, js/app.js
```

## OOP concepts used (for your viva)
| Concept | Where |
|---|---|
| Abstraction | `Product` is abstract; `getType()` has no body in the base class |
| Inheritance | `PackagedProduct` and `PerishableProduct` extend `Product` |
| Polymorphism | `getEffectiveDiscount()` is overridden by `PerishableProduct` (adds clearance discount); discount rules are called through their interface |
| Encapsulation | Private fields with getters/setters; stock can only change through `addStock()` / `reduceStock()` |
| Interfaces / Strategy pattern | `ItemDiscountRule`, `BillDiscountRule` with `ProductDiscountRule`, `BulkDiscountRule`, `SlabBillDiscountRule` |
| Custom exception | `InsufficientStockException` stops a sale when stock is short |
| Collections | `LinkedHashMap` for products, `List` for bills and counters |
| Serialization | `Store` and the model classes implement `Serializable` to save data to a file |
| Multithreading | The server handles requests on a thread pool; billing is `synchronized` so two counters cannot sell the same last item |
| Singleton | `Store.get()` returns the one shared data store |

## Discount rules
1. **Product offer**: the discount set on the product (plus 10% extra if a perishable item expires within 2 days).
2. **Bulk discount** (per line): 3% for 10+ units, 5% for 20+ units.
3. Line discounts are added together (maximum 90%), then GST of the category is added.
4. **Basket discount** on the bill total: 2% from ₹1,000, 5% from ₹3,000, 8% from ₹6,000.

## REST API
| Method and path | Purpose |
|---|---|
| `GET /api/products` | list products |
| `POST /api/products` | add product |
| `PUT /api/products/{id}` | edit product |
| `DELETE /api/products/{id}` | delete product |
| `POST /api/products/{id}/stock` | add stock, body `{"quantity": 20}` |
| `GET /api/categories`, `POST /api/categories` | list / add category |
| `GET /api/counters`, `POST /api/counters` | list / add counter |
| `POST /api/bills` | create bill: `{"counterId":1,"customer":"Ravi","paymentMode":"UPI","items":[{"productId":"P1001","quantity":2}]}` |
| `GET /api/bills`, `GET /api/bills/{id}` | bill history / one bill |
| `GET /api/reports` | numbers for the dashboard |

## Troubleshooting
- **"javac is not recognized"**: you have only a JRE. Install a JDK (for example Temurin 17) and reopen the terminal.
- **Port already in use**: start with another port, for example `PORT=9000 ./run.sh`.
- **Want fresh sample data**: stop the server and delete the `data` folder.
- The page uses Google Fonts. Offline, it falls back to system fonts and everything still works.
