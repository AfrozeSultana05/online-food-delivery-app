Online Food Delivery App (JSP + Servlets + JDBC + MySQL)

This is a resume-ready end-to-end mini food delivery system with modern delivery app flows:
register/login -> restaurants -> menu -> cart -> checkout -> place order -> order tracking
Admin: add restaurants/menu items + update order status
Checkout supports payment method selection (COD/UPI/Card) with transaction reference.

Admin credentials (created by `schema.sql`):
- Email: `admin@fodd.com`
- Password: `admin123`

## Setup (one time)

1. Create/import database
   - Open MySQL Workbench
   - Run `src/main/resources/schema.sql` from this project folder
   - This creates database: `Food_delivery`

2. Configure DB connection
   - Open `src/main/resources/db.properties`
   - Ensure `db.name=Food_delivery`
   - Set `db.password=YOUR_MYSQL_ROOT_PASSWORD`

3. Import project to Eclipse
   - Eclipse: `File > Import > Existing Maven Projects`
   - Select folder: `Food_delivery`

4. Configure Tomcat
   - Right click project -> `Properties`
   - `Targeted Runtimes` -> choose your `Tomcat 10.1.36`

## Run (each time)

1. Start Tomcat in Eclipse
   - Right click project -> `Run As > Run on Server`

2. Open the app in browser
   - Go to:
     - `http://localhost:8080/<project-context>/`

   Where `<project-context>` is your Eclipse project context. Usually it matches the WAR name:
   - `fodd-delivery`

   Screens in the app:
   - Browse restaurants: `/app?action=restaurants`
   - Menu: `/app?action=menu&restaurantId=...`
   - Cart: `/app?action=viewCart`
   - Checkout/Place order: `/app?action=checkout` then `Place Order`
   - My orders: `/app?action=myOrders`
   - Admin orders: `/app?action=adminOrders`

