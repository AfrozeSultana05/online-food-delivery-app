package com.fodd;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@WebServlet(urlPatterns = {"/app"})
public class FoddServlet extends HttpServlet {

  private static final List<String> ADMIN_STATUSES =
      Arrays.asList("PLACED", "ACCEPTED", "PACKED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED");

  @SuppressWarnings("unchecked")
  private Map<Integer, Integer> getCart(HttpSession session) {
    Object c = session.getAttribute("cart");
    if (c instanceof Map) return (Map<Integer, Integer>) c;
    Map<Integer, Integer> cart = new LinkedHashMap<>();
    session.setAttribute("cart", cart);
    return cart;
  }

  private Integer getCartRestaurantId(HttpSession session) {
    Object r = session.getAttribute("cartRestaurantId");
    return (r instanceof Integer) ? (Integer) r : null;
  }

  private void setCartRestaurantId(HttpSession session, Integer restaurantId) {
    session.setAttribute("cartRestaurantId", restaurantId);
  }

  private void clearCart(HttpSession session) {
    session.removeAttribute("cart");
    session.removeAttribute("cartRestaurantId");
  }

  private int cartCount(Map<Integer, Integer> cart) {
    int total = 0;
    for (int qty : cart.values()) total += qty;
    return total;
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> getCurrentUser(HttpSession session) {
    Object u = session.getAttribute("user");
    return (u instanceof Map) ? (Map<String, Object>) u : null;
  }

  private boolean isLoggedIn(HttpSession session) {
    return getCurrentUser(session) != null;
  }

  private boolean isAdmin(HttpSession session) {
    Map<String, Object> u = getCurrentUser(session);
    return u != null && "ADMIN".equals(String.valueOf(u.get("role")));
  }

  private void forwardIndex(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    req.getRequestDispatcher("/index.jsp").forward(req, resp);
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    String action = safe(req.getParameter("action"), "restaurants");
    HttpSession session = req.getSession();

    Map<String, Object> user = getCurrentUser(session);
    if (user != null) req.setAttribute("user", user);

    Map<Integer, Integer> cart = getCart(session);
    req.setAttribute("cartCount", cartCount(cart));

    try {
      switch (action) {
        case "logout":
          session.invalidate();
          resp.sendRedirect(req.getContextPath() + "/");
          return;

        case "restaurants":
          showRestaurants(req);
          forwardIndex(req, resp);
          return;

        case "menu":
          int menuRestaurantId = parseInt(req.getParameter("restaurantId"), -1);
          if (menuRestaurantId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/app?action=restaurants");
            return;
          }
          showMenu(req, menuRestaurantId);
          forwardIndex(req, resp);
          return;

        case "itemsByCategory":
          int categoryId = parseInt(req.getParameter("categoryId"), -1);
          if (categoryId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/app?action=restaurants");
            return;
          }
          showItemsByCategory(req, categoryId);
          forwardIndex(req, resp);
          return;

        case "viewCart":
          if (!requireLogged(req, resp)) return;
          showCartView(req, "cart");
          forwardIndex(req, resp);
          return;

        case "checkout":
          if (!requireLogged(req, resp)) return;
          showCartView(req, "checkout");
          forwardIndex(req, resp);
          return;

        case "myOrders":
          if (!requireLogged(req, resp)) return;
          showMyOrders(req);
          forwardIndex(req, resp);
          return;

        // Admin
        case "adminRestaurants":
          if (!requireAdmin(req, resp)) return;
          showAdminRestaurants(req);
          forwardIndex(req, resp);
          return;

        case "adminMenu":
          if (!requireAdmin(req, resp)) return;
          showAdminMenu(req, parseInt(req.getParameter("restaurantId"), -1));
          forwardIndex(req, resp);
          return;

        case "adminOrders":
          if (!requireAdmin(req, resp)) return;
          showAdminOrders(req);
          forwardIndex(req, resp);
          return;

        default:
          showRestaurants(req);
          forwardIndex(req, resp);
      }
    } catch (RuntimeException e) {
      req.setAttribute("message", "Error: " + e.getMessage());
      showRestaurants(req);
      forwardIndex(req, resp);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    String action = safe(req.getParameter("action"), "");
    HttpSession session = req.getSession();

    Map<String, Object> user = getCurrentUser(session);
    if (user != null) req.setAttribute("user", user);

    Map<Integer, Integer> cart = getCart(session);
    req.setAttribute("cartCount", cartCount(cart));

    try {
      switch (action) {
        // AUTH
        case "login":
          handleLogin(req, resp);
          return;

        case "register":
          handleRegister(req, resp);
          return;

        // CART
        case "cartAdd":
          if (!requireLogged(req, resp)) return;
          cartAdd(req, session);
          resp.sendRedirect(req.getContextPath() + "/app?action=viewCart");
          return;

        case "cartUpdate":
          if (!requireLogged(req, resp)) return;
          cartUpdate(req, session);
          resp.sendRedirect(req.getContextPath() + "/app?action=viewCart");
          return;

        case "cartRemove":
          if (!requireLogged(req, resp)) return;
          cartRemove(req, session);
          resp.sendRedirect(req.getContextPath() + "/app?action=viewCart");
          return;

        case "cartClear":
          if (!requireLogged(req, resp)) return;
          clearCart(session);
          resp.sendRedirect(req.getContextPath() + "/app?action=restaurants");
          return;

        // CHECKOUT
        case "placeOrder":
          if (!requireLogged(req, resp)) return;
          placeOrder(req, resp);
          return;

        case "cancelOrder":
          if (!requireLogged(req, resp)) return;
          cancelCustomerOrder(req, resp);
          return;

        // ADMIN
        case "adminAddRestaurant":
          if (!requireAdmin(req, resp)) return;
          adminAddRestaurant(req);
          resp.sendRedirect(req.getContextPath() + "/app?action=adminRestaurants");
          return;

        case "adminAddMenuItem":
          if (!requireAdmin(req, resp)) return;
          adminAddMenuItem(req);
          int rid = parseInt(req.getParameter("restaurantId"), -1);
          resp.sendRedirect(req.getContextPath() + "/app?action=adminMenu&restaurantId=" + rid);
          return;

        case "adminUpdateOrderStatus":
          if (!requireAdmin(req, resp)) return;
          adminUpdateOrderStatus(req);
          resp.sendRedirect(req.getContextPath() + "/app?action=adminOrders");
          return;

        default:
          resp.sendRedirect(req.getContextPath() + "/");
      }
    } catch (RuntimeException e) {
      req.setAttribute("view", "restaurants");
      req.setAttribute("message", "Error: " + e.getMessage());
      showRestaurants(req);
      forwardIndex(req, resp);
    }
  }

  // ---------------- AUTH ----------------

  private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    String email = safe(req.getParameter("email"), "").trim().toLowerCase();
    String password = safe(req.getParameter("password"), "");

    Map<String, Object> userRow = DBUtil.queryOne("SELECT * FROM users WHERE email=?", email);
    if (userRow == null) {
      req.setAttribute("view", "login");
      req.setAttribute("message", "Invalid email or password.");
      forwardIndex(req, resp);
      return;
    }

    String storedHash = String.valueOf(userRow.get("password_hash"));
    String givenHash = PasswordUtil.sha256Hex(password);

    if (!storedHash.equals(givenHash)) {
      req.setAttribute("view", "login");
      req.setAttribute("message", "Invalid email or password.");
      forwardIndex(req, resp);
      return;
    }

    HttpSession session = req.getSession();
    Map<String, Object> minimal = new HashMap<>();
    minimal.put("id", userRow.get("id"));
    minimal.put("name", userRow.get("name"));
    minimal.put("email", userRow.get("email"));
    minimal.put("role", userRow.get("role"));
    session.setAttribute("user", minimal);

    if ("ADMIN".equals(String.valueOf(minimal.get("role")))) {
      resp.sendRedirect(req.getContextPath() + "/app?action=adminOrders");
    } else {
      resp.sendRedirect(req.getContextPath() + "/app?action=restaurants");
    }
  }

  private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    String name = safe(req.getParameter("name"), "").trim();
    String email = safe(req.getParameter("email"), "").trim().toLowerCase();
    String password = safe(req.getParameter("password"), "");

    if (name.length() < 2 || email.isEmpty() || password.length() < 4) {
      req.setAttribute("view", "register");
      req.setAttribute("message", "Please fill valid name, email, and password (min 4 chars).");
      forwardIndex(req, resp);
      return;
    }

    Map<String, Object> existing = DBUtil.queryOne("SELECT id FROM users WHERE email=?", email);
    if (existing != null) {
      req.setAttribute("view", "login");
      req.setAttribute("message", "Email already exists. Please login.");
      forwardIndex(req, resp);
      return;
    }

    String hash = PasswordUtil.sha256Hex(password);
    DBUtil.update(
        "INSERT INTO users (name, email, password_hash, role) VALUES (?,?,?, 'CUSTOMER')",
        name, email, hash
    );

    resp.sendRedirect(req.getContextPath() + "/index.jsp?login=1");
  }

  // ---------------- BROWSE ----------------

  private void showRestaurants(HttpServletRequest req) {
    ensureSeedDataIfEmpty();

    String q = safe(req.getParameter("q"), "").trim();
    List<Map<String, Object>> featuredRestaurants = dedupeRestaurantsById(DBUtil.query(
        "SELECT id, name, address, image_url, rating, price_range, type_label " +
            "FROM restaurants ORDER BY created_at DESC LIMIT 3"
    ));

    List<Map<String, Object>> restaurants;
    if (!q.isEmpty()) {
      String like = "%" + q.toLowerCase(Locale.ROOT) + "%";
      // Subquery avoids duplicate restaurant rows when many menu rows match the search.
      restaurants = DBUtil.query(
          "SELECT r.id, r.name, r.address, r.image_url, r.rating, r.price_range, r.type_label, r.service_modes " +
              "FROM restaurants r " +
              "WHERE LO+WER(r.name) LIKE ? OR LOWER(r.address) LIKE ? OR r.id IN (" +
              "  SELECT DISTINCT mi.restaurant_id FROM menu_items mi " +
              "  LEFT JOIN categories c ON c.id=mi.category_id " +
              "  WHERE LOWER(mi.name) LIKE ? OR LOWER(COALESCE(c.name,'')) LIKE ?" +
              ") " +
              "ORDER BY r.created_at DESC " +
              "LIMIT 50",
          like, like, like, like
      );
    } else {
      restaurants = DBUtil.query(
          "SELECT id, name, address, image_url, rating, price_range, type_label, service_modes " +
              "FROM restaurants ORDER BY created_at DESC"
      );
    }

    restaurants = dedupeRestaurantsById(restaurants);

    List<Map<String, Object>> categories = DBUtil.query(
        "SELECT id, name, image_url FROM categories " +
            "WHERE LOWER(TRIM(name)) NOT IN ('snacks', 'desserts', 'beverages', 'tea & coffee') ORDER BY name"
    );

    req.setAttribute("view", "restaurants");
    req.setAttribute("restaurants", restaurants);
    req.setAttribute("categories", categories);
    req.setAttribute("featuredRestaurants", featuredRestaurants);
    req.setAttribute("q", q);
  }

  /** One row per restaurant id (preserves first occurrence order). */
  private List<Map<String, Object>> dedupeRestaurantsById(List<Map<String, Object>> rows) {
    if (rows == null || rows.isEmpty()) return rows;
    Map<Long, Map<String, Object>> byId = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) {
      Object idObj = row.get("id");
      if (idObj == null) idObj = row.get("ID");
      if (!(idObj instanceof Number)) continue;
      long id = ((Number) idObj).longValue();
      byId.putIfAbsent(id, row);
    }
    return new ArrayList<>(byId.values());
  }

  private void ensureSeedDataIfEmpty() {
    ensureSchemaUpToDate();
    applyMenuDataCleanup();

    Map<String, Object> row = DBUtil.queryOne("SELECT COUNT(*) AS cnt FROM restaurants");
    long cnt = (row == null || row.get("cnt") == null) ? 0 : ((Number) row.get("cnt")).longValue();
    if (cnt > 0) {
      ensureExtendedRestaurantsAndCategories();
      ensureRichMenuForAllRestaurants();
      ensureLocalSpecialsForAllRestaurants();
      return;
    }

    // Categories (safe inserts)
    DBUtil.update(
        "INSERT INTO categories (name, image_url) " +
            "SELECT 'South Indian', 'https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=800&q=80' " +
            "WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name='South Indian')"
    );
    DBUtil.update(
        "INSERT INTO categories (name, image_url) " +
            "SELECT 'North Indian', 'https://images.unsplash.com/photo-1631515243349-e0cb75fb8d3a?auto=format&fit=crop&w=800&q=80' " +
            "WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name='North Indian')"
    );
    DBUtil.update(
        "INSERT INTO categories (name, image_url) " +
            "SELECT 'Chinese', 'https://images.unsplash.com/photo-1604909052743-94e838986d24?auto=format&fit=crop&w=800&q=80' " +
            "WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name='Chinese')"
    );
    DBUtil.update(
        "INSERT INTO categories (name, image_url) " +
            "SELECT 'Biryani', 'https://images.unsplash.com/photo-1633945274405-b6c8069047b0?auto=format&fit=crop&w=800&q=80' " +
            "WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name='Biryani')"
    );
    // Restaurants
    DBUtil.update(
        "INSERT INTO restaurants (name, rating, price_range, type_label, address, service_modes, image_url) VALUES (?,?,?,?,?,?,?)",
        "VR Grand Family Restaurant & Mini Function Hall",
        new java.math.BigDecimal("4.1"),
        "₹200–400",
        "Restaurant",
        "besides manam venkatareddy petrol bunk, Ongole - Kurnool Main Rd",
        "Dine-in, Drive-through, No-contact delivery",
        "https://images.unsplash.com/photo-1552566626-52f8b828add9?auto=format&fit=crop&w=1400&q=80"
    );
    DBUtil.update(
        "INSERT INTO restaurants (name, rating, price_range, type_label, address, service_modes, image_url) VALUES (?,?,?,?,?,?,?)",
        "Hotel Abhilash",
        new java.math.BigDecimal("4.6"),
        "₹1–200",
        "Restaurant",
        "Giddalur, Andhra Pradesh",
        "Dine-in, Drive-through",
        "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1400&q=80"
    );
    DBUtil.update(
        "INSERT INTO restaurants (name, rating, price_range, type_label, address, service_modes, image_url) VALUES (?,?,?,?,?,?,?)",
        "Aayan's Biryani Parcel Point",
        new java.math.BigDecimal("3.9"),
        "₹200–400",
        "Chicken",
        "Sannidi Complex, Nataraj St",
        "Dine-in, Drive-through, No-contact delivery",
        "https://images.unsplash.com/photo-1599043513900-ed6fe01d3833?auto=format&fit=crop&w=1400&q=80"
    );

    // Menu items (attach to restaurants by name)
    DBUtil.update(
        "INSERT INTO menu_items (restaurant_id, category_id, name, description, price, image_url, is_available) " +
            "SELECT r.id, c.id, ?, ?, ?, ?, 1 " +
            "FROM restaurants r JOIN categories c ON c.name=? " +
            "WHERE r.name=? " +
            "AND NOT EXISTS (SELECT 1 FROM menu_items m WHERE m.restaurant_id=r.id AND m.name=?)",
        "Masala Dosa",
        "Crispy dosa with potato masala filling.",
        new java.math.BigDecimal("120.00"),
        "https://images.unsplash.com/photo-1630383249896-424e482df921?auto=format&fit=crop&w=900&q=80",
        "South Indian",
        "Hotel Abhilash",
        "Masala Dosa"
    );
    DBUtil.update(
        "INSERT INTO menu_items (restaurant_id, category_id, name, description, price, image_url, is_available) " +
            "SELECT r.id, c.id, ?, ?, ?, ?, 1 " +
            "FROM restaurants r JOIN categories c ON c.name=? " +
            "WHERE r.name=? " +
            "AND NOT EXISTS (SELECT 1 FROM menu_items m WHERE m.restaurant_id=r.id AND m.name=?)",
        "Butter Chicken (Murgh Makhani)",
        "Creamy tomato-based chicken curry.",
        new java.math.BigDecimal("320.00"),
        "https://images.unsplash.com/photo-1565557623262-b51c2513a641?auto=format&fit=crop&w=900&q=80",
        "North Indian",
        "VR Grand Family Restaurant & Mini Function Hall",
        "Butter Chicken (Murgh Makhani)"
    );
    DBUtil.update(
        "INSERT INTO menu_items (restaurant_id, category_id, name, description, price, image_url, is_available) " +
            "SELECT r.id, c.id, ?, ?, ?, ?, 1 " +
            "FROM restaurants r JOIN categories c ON c.name=? " +
            "WHERE r.name=? " +
            "AND NOT EXISTS (SELECT 1 FROM menu_items m WHERE m.restaurant_id=r.id AND m.name=?)",
        "Biryani",
        "Fragrant layered rice dish with spices.",
        new java.math.BigDecimal("280.00"),
        "https://images.unsplash.com/photo-1626804475297-41608ea09aeb?auto=format&fit=crop&w=900&q=80",
        "Biryani",
        "Aayan's Biryani Parcel Point",
        "Biryani"
    );

    ensureExtendedRestaurantsAndCategories();
    ensureRichMenuForAllRestaurants();
    ensureLocalSpecialsForAllRestaurants();
  }

  private void ensureExtendedRestaurantsAndCategories() {
    String[][] categories = new String[][]{
        {"Indian", "https://images.unsplash.com/photo-1589302168068-964664d93dc0?auto=format&fit=crop&w=800&q=80"},
        {"North Indian", "https://images.unsplash.com/photo-1631515243349-e0cb75fb8d3a?auto=format&fit=crop&w=800&q=80"},
        {"South Indian", "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=800&q=80"},
        {"Chinese", "https://images.unsplash.com/photo-1604909052743-94e838986d24?auto=format&fit=crop&w=800&q=80"},
        {"Western Foods", "https://images.unsplash.com/photo-1515003197210-e0cd71810b5f?auto=format&fit=crop&w=800&q=80"},
        {"Biryani", "https://images.unsplash.com/photo-1633945274405-b6c8069047b0?auto=format&fit=crop&w=800&q=80"},
    };
    for (String[] c : categories) {
      DBUtil.update(
          "INSERT INTO categories (name, image_url) SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name=?)",
          c[0], c[1], c[0]
      );
    }
    normalizeWesternCategory();

    String[][] restaurants = new String[][]{
        {"VR Grand Family Restaurant & Mini Function Hall", "4.1", "₹200–400", "Restaurant", "besides manam venkatareddy petrol bunk, Ongole - Kurnool Main Rd", "Dine-in, Drive-through, No-contact delivery", "https://images.unsplash.com/photo-1552566626-52f8b828add9?auto=format&fit=crop&w=1400&q=80"},
        {"Hotel Abhilash", "4.6", "₹1–200", "Restaurant", "Giddalur, Andhra Pradesh", "Dine-in, Drive-through", "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1400&q=80"},
        {"Hotel Rajasthan", "3.8", "₹1–200", "Takeout restaurant", "Nr bhooma lodge", "Dine-in, Drive-through, No-contact delivery", "https://images.unsplash.com/photo-1466978913421-dad2ebd01d17?auto=format&fit=crop&w=1400&q=80"},
        {"Shri Delhi family restaurant", "5.0", "₹200–400", "Restaurant", "Nandyal, to, Ongole - Kurnool Main Rd, near Mr chai", "Dine-in, Drive-through, Delivery", "https://images.unsplash.com/photo-1424847651672-bf20a4b0982b?auto=format&fit=crop&w=1400&q=80"},
        {"Aayan's Biryani Parcel Point", "3.9", "₹200–400", "Chicken", "Sannidi Complex, Nataraj St", "Dine-in, Drive-through, No-contact delivery", "https://images.unsplash.com/photo-1599043513900-ed6fe01d3833?auto=format&fit=crop&w=1400&q=80"},
        {"Dream Restaurant", "4.0", "₹200–400", "Family-friendly", "7XHX+XVW", "Dine-in, Drive-through, No-contact delivery", "https://images.unsplash.com/photo-1559339352-11d035aa65de?auto=format&fit=crop&w=1400&q=80"},
        {"New Gongura Family Restaurant", "3.8", "₹200–400", "Restaurant", "Manappuram Gold Finance Downstairs, Near Kummaram Katta", "Dine-in, Takeaway, Delivery", "https://images.unsplash.com/photo-1550966871-3ed3cdb5ed0c?auto=format&fit=crop&w=1400&q=80"},
        {"Shilpa Garden Restaurant", "3.8", "₹200–400", "Non Vegetarian Restaurant", "9WHJ+JQV, Ongole - Kurnool Main Rd, near Venkateswara Theater", "Dine-in, Drive-through, Delivery", "https://images.unsplash.com/photo-1592861956120-e524fc739696?auto=format&fit=crop&w=1400&q=80"},
        {"Swagath Restaurant", "3.4", "₹200–400", "Restaurant", "9WHF+F8F, Nandyala road, near Canara Bank(formerly Syndicate Bank)", "Dine-in, Takeaway, Delivery", "https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=1400&q=80"}
    };
    for (String[] r : restaurants) {
      DBUtil.update(
          "INSERT INTO restaurants (name, rating, price_range, type_label, address, service_modes, image_url) " +
              "SELECT ?, CAST(? AS DECIMAL(2,1)), ?, ?, ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM restaurants WHERE name=?)",
          r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[0]
      );
    }
  }

  private void normalizeWesternCategory() {
    Map<String, Object> oldRow = DBUtil.queryOne("SELECT id FROM categories WHERE name='Foreign Food'");
    if (oldRow == null) return;
    int oldId = ((Number) oldRow.get("id")).intValue();

    Map<String, Object> newRow = DBUtil.queryOne("SELECT id FROM categories WHERE name='Western Foods'");
    if (newRow == null) {
      DBUtil.update("UPDATE categories SET name='Western Foods' WHERE id=?", oldId);
      return;
    }

    int newId = ((Number) newRow.get("id")).intValue();
    DBUtil.update("UPDATE menu_items SET category_id=? WHERE category_id=?", newId, oldId);
    DBUtil.update("DELETE FROM categories WHERE id=?", oldId);
  }

  private void ensureRichMenuForAllRestaurants() {
    String[][] dishes = new String[][]{
        {"Butter Chicken", "North Indian", "Creamy tomato chicken curry", "320", "https://images.unsplash.com/photo-1565557623262-b51c2513a641?auto=format&fit=crop&w=900&q=80"},
        {"Biryani", "Biryani", "Fragrant layered rice dish", "280", "https://images.unsplash.com/photo-1626804475297-41608ea09aeb?auto=format&fit=crop&w=900&q=80"},
        {"Garlic Naan", "Indian", "Leavened flatbread with garlic butter", "70", "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=900&q=80"},
        {"Masala Dosa", "South Indian", "Crispy dosa with masala filling", "120", "https://images.unsplash.com/photo-1630383249896-424e482df921?auto=format&fit=crop&w=900&q=80"},
        {"Paneer Butter Masala", "North Indian", "Rich paneer tomato gravy", "250", "https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=900&q=80"},
        {"Tandoori Chicken", "Indian", "Yogurt-marinated roasted chicken", "300", "https://images.unsplash.com/photo-1610057099431-d73a1c9d2f2f?auto=format&fit=crop&w=900&q=80"},
        {"Dal Makhani", "North Indian", "Slow-cooked black lentils", "190", "https://images.unsplash.com/photo-1642821373181-696a54913e93?auto=format&fit=crop&w=900&q=80"},
        {"Samosa", "Indian", "Crispy pastry with savory filling", "40", "https://images.unsplash.com/photo-1601050690597-df0568f70950?auto=format&fit=crop&w=900&q=80"},
        {"Palak Paneer", "North Indian", "Spinach and cottage cheese curry", "220", "https://images.unsplash.com/photo-1690401767645-595de0e0e5f8?auto=format&fit=crop&w=900&q=80"},
        {"Hakka Noodles", "Chinese", "Wok tossed noodles and veggies", "210", "https://images.unsplash.com/photo-1612929633738-8fe44f7ec841?auto=format&fit=crop&w=900&q=80"},
        {"Veg Fried Rice", "Chinese", "Stir fried rice with vegetables", "190", "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=900&q=80"},
        {"Chicken Manchurian", "Chinese", "Spicy Indo-Chinese chicken balls", "260", "https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=900&q=80"},
        {"Spring Rolls", "Chinese", "Crispy veg spring rolls", "170", "https://images.unsplash.com/photo-1606502973842-f64bc2785fe5?auto=format&fit=crop&w=900&q=80"},
        {"Margherita Pizza", "Western Foods", "Classic Italian pizza", "260", "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?auto=format&fit=crop&w=900&q=80"},
        {"White Sauce Pasta", "Western Foods", "Creamy alfredo pasta", "240", "https://images.unsplash.com/photo-1473093295043-cdd812d0e601?auto=format&fit=crop&w=900&q=80"},
        {"Veg Burger", "Western Foods", "Crispy patty burger", "160", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=900&q=80"},
        {"Chicken Burger", "Western Foods", "Juicy chicken burger", "190", "https://images.unsplash.com/photo-1550317138-10000687a72b?auto=format&fit=crop&w=900&q=80"},
        {"French Fries", "Western Foods", "Crispy potato fries", "120", "https://images.unsplash.com/photo-1630384060421-cb20d0e0649d?auto=format&fit=crop&w=900&q=80"},
        {"Veg Momos", "Chinese", "Steamed momos with spicy chutney", "150", "https://images.unsplash.com/photo-1612257998511-8896f6f4f2d6?auto=format&fit=crop&w=900&q=80"},
        {"Chicken Momos", "Chinese", "Juicy chicken momos", "180", "https://images.unsplash.com/photo-1612257998511-8896f6f4f2d6?auto=format&fit=crop&w=900&q=80"},
        {"Veg Noodles", "Chinese", "Street-style veg noodles", "170", "https://images.unsplash.com/photo-1612929633738-8fe44f7ec841?auto=format&fit=crop&w=900&q=80"},
        {"Chicken Noodles", "Chinese", "Wok-tossed chicken noodles", "210", "https://images.unsplash.com/photo-1612929633738-8fe44f7ec841?auto=format&fit=crop&w=900&q=80"},
        {"Gobi Manchurian", "Chinese", "Crispy gobi in spicy manchurian sauce", "190", "https://images.unsplash.com/photo-1606491956689-2ea8668806c2?auto=format&fit=crop&w=900&q=80"},
        {"Mutton Curry", "Indian", "Slow-cooked spicy mutton curry", "340", "https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=900&q=80"},
        {"Fish Fry", "Indian", "Crisp fried fish fillet", "300", "https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?auto=format&fit=crop&w=900&q=80"},
        {"Veg Thali", "Indian", "Traditional Indian full meal", "220", "https://images.unsplash.com/photo-1589302168068-964664d93dc0?auto=format&fit=crop&w=900&q=80"},
    };

    List<Map<String, Object>> restaurants = DBUtil.query("SELECT id, name FROM restaurants ORDER BY id");
    for (Map<String, Object> r : restaurants) {
      int rid = ((Number) r.get("id")).intValue();
      String rname = String.valueOf(r.get("name"));
      Map<String, Object> cntRow = DBUtil.queryOne("SELECT COUNT(*) AS cnt FROM menu_items WHERE restaurant_id=?", rid);
      long current = (cntRow == null || cntRow.get("cnt") == null) ? 0 : ((Number) cntRow.get("cnt")).longValue();
      if (current >= 15) continue;

      int needed = (int) Math.min(25 - current, dishes.length);
      int idx = 0;
      while (needed > 0 && idx < dishes.length && countMenuItemsForRestaurant(rid) < 25) {
        String[] d = dishes[idx];
        String itemName = d[0];
        insertMenuItemIfPossible(rid, itemName, d[2] + " - " + rname, d[3], d[1]);
        idx++;
        needed--;
      }
    }
  }

  private void ensureLocalSpecialsForAllRestaurants() {
    String[][] localDishes = new String[][]{
        {"Masala Dosa", "South Indian", "Crispy golden dosa with flavorful potato masala", "130", "https://images.unsplash.com/photo-1630383249896-424e482df921?auto=format&fit=crop&w=900&q=80"},
        {"Idli Sambar", "South Indian", "Soft steamed idlis with hot sambar and chutney", "90", "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=900&q=80"},
        {"Pulihora", "South Indian", "Tangy tamarind rice with peanuts and curry leaves", "110", "https://images.unsplash.com/photo-1589302168068-964664d93dc0?auto=format&fit=crop&w=900&q=80"},
        {"Ghee Podi Idli", "South Indian", "Mini idlis tossed in spicy podi and ghee", "140", "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=900&q=80"}
    };

    List<Map<String, Object>> restaurants = DBUtil.query("SELECT id, name FROM restaurants ORDER BY id");
    for (Map<String, Object> r : restaurants) {
      int rid = ((Number) r.get("id")).intValue();
      String rname = String.valueOf(r.get("name"));
      for (String[] d : localDishes) {
        if (countMenuItemsForRestaurant(rid) >= 25) break;
        String itemName = d[0];
        insertMenuItemIfPossible(rid, itemName, d[2] + " - " + rname, d[3], d[1]);
      }
    }
  }

  private long countMenuItemsForRestaurant(int restaurantId) {
    Map<String, Object> row = DBUtil.queryOne(
        "SELECT COUNT(*) AS cnt FROM menu_items WHERE restaurant_id=?",
        restaurantId
    );
    if (row == null) return 0;
    Object v = row.get("cnt");
    if (v == null) v = row.get("CNT");
    if (v == null && !row.isEmpty()) v = row.values().iterator().next();
    return (v == null) ? 0 : ((Number) v).longValue();
  }

  private void insertMenuItemIfPossible(int restaurantId, String name, String description, String price, String categoryName) {
    DBUtil.update(
        "INSERT INTO menu_items (restaurant_id, category_id, name, description, price, image_url, is_available) " +
            "SELECT ?, c.id, ?, ?, CAST(? AS DECIMAL(10,2)), ?, 1 FROM categories c WHERE c.name=? " +
            "AND NOT EXISTS (SELECT 1 FROM menu_items m WHERE m.restaurant_id=? AND m.name=?)",
        restaurantId,
        name,
        description,
        price,
        imageUrlForDish(name),
        categoryName,
        restaurantId,
        name
    );
  }

  private String imageUrlForDish(String dishName) {
    String n = dishName.toLowerCase(Locale.ROOT);
    if (n.contains("butter chicken")) {
      return "https://images.unsplash.com/photo-1565557623262-b51c2513a641?auto=format&fit=crop&w=900&q=80";
    }
    if (n.contains("naan") || n.contains("kulcha")) {
      return "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=900&q=80";
    }
    return "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=900&q=80";
  }

  private void ensureSchemaUpToDate() {
    // Works on H2 (MODE=MySQL) and MySQL.
    addColumnIfMissing("restaurants", "rating", "DECIMAL(2,1)");
    addColumnIfMissing("restaurants", "price_range", "VARCHAR(50)");
    addColumnIfMissing("restaurants", "type_label", "VARCHAR(120)");
    addColumnIfMissing("restaurants", "service_modes", "VARCHAR(255)");

    addColumnIfMissing("menu_items", "image_url", "VARCHAR(500)");
    addColumnIfMissing("menu_items", "category_id", "INT");
    addColumnIfMissing("menu_items", "is_available", "TINYINT(1) DEFAULT 1");

    addColumnIfMissing("orders", "payment_method", "VARCHAR(20) DEFAULT 'COD'");
    addColumnIfMissing("orders", "payment_status", "VARCHAR(30) DEFAULT 'PENDING_COD'");
    addColumnIfMissing("orders", "transaction_ref", "VARCHAR(80)");
    addColumnIfMissing("orders", "delivery_location", "VARCHAR(500)");
    addColumnIfMissing("orders", "updated_at", "TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
  }

  /**
   * Remove hidden category sections (snacks, desserts, beverages, tea & coffee), Punugulu items,
   * and fix known-broken Unsplash URLs for butter chicken and naan items.
   */
  private void applyMenuDataCleanup() {
    try {
      DBUtil.update("DELETE FROM menu_items WHERE LOWER(TRIM(name)) = 'punugulu'");
      DBUtil.update(
          "DELETE FROM menu_items WHERE category_id IN (SELECT id FROM categories WHERE LOWER(TRIM(name)) IN ('snacks','desserts','beverages','tea & coffee'))");
      DBUtil.update(
          "DELETE FROM categories WHERE LOWER(TRIM(name)) IN ('snacks','desserts','beverages','tea & coffee')");

      String butterImg =
          "https://images.unsplash.com/photo-1565557623262-b51c2513a641?auto=format&fit=crop&w=900&q=80";
      String naanImg =
          "https://images.unsplash.com/photo-1626074353765-517a681e40be?auto=format&fit=crop&w=900&q=80";
      DBUtil.update(
          "UPDATE menu_items SET image_url=? WHERE LOWER(TRIM(name)) IN ('butter chicken', 'butter chicken (murgh makhani)')",
          butterImg);
      DBUtil.update(
          "UPDATE menu_items SET image_url=? WHERE LOWER(TRIM(name)) IN ('garlic naan', 'naan / garlic naan', 'butter naan', 'stuffed kulcha')",
          naanImg);
      DBUtil.update("UPDATE menu_items SET image_url=? WHERE image_url LIKE ?", naanImg, "%photo-1613292443284%");
    } catch (RuntimeException ignored) {
      // First boot / odd DB state
    }
  }

  private void addColumnIfMissing(String table, String column, String ddlType) {
    if (columnExists(table, column)) return;
    try {
      DBUtil.update("ALTER TABLE " + table + " ADD COLUMN " + column + " " + ddlType);
    } catch (RuntimeException e) {
      // If two requests run at the same time, second can see "duplicate column".
      // Safe to ignore in that case.
    }
  }

  private boolean columnExists(String table, String column) {
    // H2: INFORMATION_SCHEMA.COLUMNS, table/column names may be upper-case.
    // MySQL: INFORMATION_SCHEMA.COLUMNS also exists.
    try {
      Map<String, Object> row = DBUtil.queryOne(
          "SELECT COUNT(*) AS cnt FROM INFORMATION_SCHEMA.COLUMNS " +
              "WHERE UPPER(TABLE_NAME)=UPPER(?) AND UPPER(COLUMN_NAME)=UPPER(?)",
          table, column
      );
      if (row == null || row.isEmpty()) return false;
      Object v = row.get("cnt");
      if (v == null) v = row.get("CNT"); // H2 may uppercase aliases
      if (v == null) v = row.values().iterator().next();
      long cnt = (v == null) ? 0 : ((Number) v).longValue();
      return cnt > 0;
    } catch (RuntimeException e) {
      // If INFORMATION_SCHEMA not accessible, fall back to try/catch
      try {
        DBUtil.queryOne("SELECT " + column + " FROM " + table + " LIMIT 1");
        return true;
      } catch (RuntimeException ignored) {
        return false;
      }
    }
  }

  private void showMenu(HttpServletRequest req, int restaurantId) {
    if (restaurantId <= 0) throw new RuntimeException("restaurantId missing.");

    applyMenuDataCleanup();

    Map<String, Object> restaurant = DBUtil.queryOne(
        "SELECT id, name, address, image_url, rating, price_range, type_label, service_modes " +
            "FROM restaurants WHERE id=?",
        restaurantId
    );
    if (restaurant == null) throw new RuntimeException("Restaurant not found.");

    List<Map<String, Object>> items = DBUtil.query(
        "SELECT id, name, description, price, image_url, is_available " +
        "FROM menu_items WHERE restaurant_id=? AND is_available=1 " +
        "ORDER BY created_at DESC",
        restaurantId
    );

    req.setAttribute("view", "menu");
    req.setAttribute("restaurant", restaurant);
    req.setAttribute("menuItems", items);
  }

  private void showItemsByCategory(HttpServletRequest req, int categoryId) {
    if (categoryId <= 0) throw new RuntimeException("categoryId missing.");

    applyMenuDataCleanup();

    Map<String, Object> category = DBUtil.queryOne(
        "SELECT id, name, image_url FROM categories WHERE id=?",
        categoryId
    );
    if (category == null) throw new RuntimeException("Category not found.");

    List<Map<String, Object>> items = DBUtil.query(
        "SELECT mi.id, mi.name, mi.description, mi.price, mi.image_url, mi.is_available, r.name as restaurant_name, r.id as restaurant_id " +
        "FROM menu_items mi " +
        "JOIN restaurants r ON mi.restaurant_id = r.id " +
        "WHERE mi.category_id=? AND mi.is_available=1 " +
        "ORDER BY mi.created_at DESC",
        categoryId
    );

    req.setAttribute("view", "itemsByCategory");
    req.setAttribute("category", category);
    req.setAttribute("menuItems", items);
  }

  // ---------------- CART / CHECKOUT ----------------

  private void cartAdd(HttpServletRequest req, HttpSession session) {
    int menuItemId = parseInt(req.getParameter("menuItemId"), -1);
    if (menuItemId <= 0) throw new RuntimeException("Invalid menu item.");

    Map<String, Object> item = DBUtil.queryOne(
        "SELECT mi.id, mi.name, mi.price, r.id AS restaurant_id " +
        "FROM menu_items mi JOIN restaurants r ON r.id=mi.restaurant_id " +
        "WHERE mi.id=? AND mi.is_available=1",
        menuItemId
    );
    if (item == null) throw new RuntimeException("Menu item not found or unavailable.");

    int newRestaurantId = ((Number) item.get("restaurant_id")).intValue();
    Integer cartRestaurantId = getCartRestaurantId(session);
    if (cartRestaurantId == null) setCartRestaurantId(session, newRestaurantId);
    else if (cartRestaurantId != newRestaurantId) {
      throw new RuntimeException("Cart already has items from another restaurant. Clear cart and try again.");
    }

    Map<Integer, Integer> cart = getCart(session);
    cart.put(menuItemId, cart.getOrDefault(menuItemId, 0) + 1);
  }

  private void cartUpdate(HttpServletRequest req, HttpSession session) {
    int menuItemId = parseInt(req.getParameter("menuItemId"), -1);
    int qty = parseInt(req.getParameter("qty"), 1);

    if (menuItemId <= 0) return;
    Map<Integer, Integer> cart = getCart(session);

    if (qty <= 0) cart.remove(menuItemId);
    else cart.put(menuItemId, qty);

    if (cart.isEmpty()) session.removeAttribute("cartRestaurantId");
  }

  private void cartRemove(HttpServletRequest req, HttpSession session) {
    int menuItemId = parseInt(req.getParameter("menuItemId"), -1);
    if (menuItemId <= 0) return;

    Map<Integer, Integer> cart = getCart(session);
    cart.remove(menuItemId);
    if (cart.isEmpty()) session.removeAttribute("cartRestaurantId");
  }

  private void showCartView(HttpServletRequest req, String viewName) {
    HttpSession session = req.getSession();
    Map<Integer, Integer> cart = getCart(session);

    if (cart.isEmpty()) {
      req.setAttribute("view", viewName);
      req.setAttribute("items", Collections.emptyList());
      req.setAttribute("restaurant", null);
      req.setAttribute("totalAmount", BigDecimal.ZERO);
      req.setAttribute("message", "Your cart is empty.");
      return;
    }

    int restaurantId = getCartRestaurantId(session);
    Map<String, Object> restaurant = DBUtil.queryOne(
        "SELECT id, name, address, image_url, rating, price_range, type_label, service_modes " +
            "FROM restaurants WHERE id=?",
        restaurantId
    );

    List<Map<String, Object>> itemRows = new ArrayList<>();
    BigDecimal total = BigDecimal.ZERO;

    for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
      int miId = e.getKey();
      int qty = e.getValue();

      Map<String, Object> row = DBUtil.queryOne(
          "SELECT id, name, price, restaurant_id FROM menu_items WHERE id=?",
          miId
      );
      if (row == null) continue;

      BigDecimal unitPrice = (BigDecimal) row.get("price");
      BigDecimal line = unitPrice.multiply(BigDecimal.valueOf(qty));
      total = total.add(line);

      Map<String, Object> out = new HashMap<>();
      out.put("menuItemId", row.get("id"));
      out.put("name", row.get("name"));
      out.put("price", row.get("price"));
      out.put("qty", qty);
      out.put("lineTotal", line);
      itemRows.add(out);
    }

    req.setAttribute("view", viewName);
    req.setAttribute("restaurant", restaurant);
    req.setAttribute("items", itemRows);
    req.setAttribute("totalAmount", total);
    if ("checkout".equals(viewName)) {
      req.setAttribute("checkoutErr", safe(req.getParameter("err"), ""));
    }
  }

  private void placeOrder(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    ensureSchemaUpToDate();
    HttpSession session = req.getSession();
    Map<Integer, Integer> cart = getCart(session);

    if (cart.isEmpty()) {
      resp.sendRedirect(req.getContextPath() + "/app?action=restaurants");
      return;
    }

    Map<String, Object> user = getCurrentUser(session);
    int userId = ((Number) user.get("id")).intValue();
    int restaurantId = getCartRestaurantId(session);
    String paymentMethod = safe(req.getParameter("paymentMethod"), "COD").trim().toUpperCase();
    String paymentStatus = "COD".equals(paymentMethod) ? "PENDING_COD" : "PAID";
    String transactionRef = safe(req.getParameter("transactionRef"), "").trim();
    String deliveryLocation = safe(req.getParameter("deliveryLocation"), "").trim();

    if (deliveryLocation.length() < 10) {
      resp.sendRedirect(req.getContextPath() + "/app?action=checkout&err=location");
      return;
    }
    if (deliveryLocation.length() > 500) {
      resp.sendRedirect(req.getContextPath() + "/app?action=checkout&err=long");
      return;
    }

    if (!Arrays.asList("COD", "UPI", "CARD").contains(paymentMethod)) {
      throw new RuntimeException("Invalid payment method.");
    }
    if (!"COD".equals(paymentMethod) && transactionRef.isEmpty()) {
      transactionRef = "TXN-" + System.currentTimeMillis();
    }

    BigDecimal total = BigDecimal.ZERO;
    for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
      int miId = e.getKey();
      int qty = e.getValue();

      Map<String, Object> row = DBUtil.queryOne("SELECT id, price FROM menu_items WHERE id=?", miId);
      if (row == null) continue;
      BigDecimal price = (BigDecimal) row.get("price");
      total = total.add(price.multiply(BigDecimal.valueOf(qty)));
    }

    long orderId = DBUtil.insertAndGetId(
        "INSERT INTO orders (user_id, restaurant_id, total_amount, status, delivery_location, payment_method, payment_status, transaction_ref) " +
            "VALUES (?,?,?,?,?,?,?,?)",
        userId, restaurantId, total, "PLACED", deliveryLocation, paymentMethod, paymentStatus, transactionRef
    );

    for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
      int miId = e.getKey();
      int qty = e.getValue();

      Map<String, Object> mi = DBUtil.queryOne("SELECT id, name, price FROM menu_items WHERE id=?", miId);
      if (mi == null) continue;

      BigDecimal unitPrice = (BigDecimal) mi.get("price");
      BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));

      DBUtil.update(
          "INSERT INTO order_items (order_id, menu_item_id, item_name, unit_price, quantity, line_total) VALUES (?,?,?,?,?,?)",
          orderId, miId, mi.get("name"), unitPrice, qty, lineTotal
      );
    }

    clearCart(session);
    resp.sendRedirect(req.getContextPath() + "/app?action=myOrders&placed=1");
  }

  private void cancelCustomerOrder(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    HttpSession session = req.getSession();
    Map<String, Object> user = getCurrentUser(session);
    int userId = ((Number) user.get("id")).intValue();
    long orderId = Long.parseLong(safe(req.getParameter("orderId"), "0"));
    if (orderId <= 0) {
      resp.sendRedirect(req.getContextPath() + "/app?action=myOrders&msg=invalid");
      return;
    }

    Map<String, Object> order = DBUtil.queryOne(
        "SELECT id, user_id, status FROM orders WHERE id=?",
        orderId
    );
    if (order == null) {
      resp.sendRedirect(req.getContextPath() + "/app?action=myOrders&msg=notfound");
      return;
    }
    int ownerId = ((Number) order.get("user_id")).intValue();
    if (ownerId != userId) {
      resp.sendRedirect(req.getContextPath() + "/app?action=myOrders&msg=forbidden");
      return;
    }

    String status = String.valueOf(order.get("status"));
    if (!"PLACED".equals(status) && !"ACCEPTED".equals(status)) {
      resp.sendRedirect(req.getContextPath() + "/app?action=myOrders&msg=cannotcancel");
      return;
    }

    DBUtil.update("UPDATE orders SET status=? WHERE id=?", "CANCELLED", orderId);
    resp.sendRedirect(req.getContextPath() + "/app?action=myOrders&msg=cancelled");
  }

  // ---------------- ORDERS ----------------

  private void showMyOrders(HttpServletRequest req) {
    ensureSchemaUpToDate();
    HttpSession session = req.getSession();
    Map<String, Object> user = getCurrentUser(session);
    int userId = ((Number) user.get("id")).intValue();

    List<Map<String, Object>> orders = DBUtil.query(
        "SELECT o.id, o.total_amount, o.status, o.delivery_location, o.payment_method, o.payment_status, o.transaction_ref, " +
        "o.created_at, o.updated_at, r.name AS restaurant_name " +
        "FROM orders o JOIN restaurants r ON r.id=o.restaurant_id " +
        "WHERE o.user_id=? ORDER BY o.created_at DESC",
        userId
    );

    req.setAttribute("view", "myOrders");
    req.setAttribute("orders", orders);
    req.setAttribute("orderMsg", safe(req.getParameter("msg"), ""));
    req.setAttribute("justPlaced", "1".equals(safe(req.getParameter("placed"), "")));
  }

  // ---------------- ADMIN ----------------

  private void showAdminRestaurants(HttpServletRequest req) {
    List<Map<String, Object>> restaurants = DBUtil.query(
        "SELECT id, name, address, image_url, rating, price_range, type_label, created_at " +
            "FROM restaurants ORDER BY created_at DESC"
    );
    req.setAttribute("view", "adminRestaurants");
    req.setAttribute("restaurants", restaurants);
  }

  private void showAdminMenu(HttpServletRequest req, int restaurantId) {
    if (restaurantId <= 0) throw new RuntimeException("restaurantId missing.");

    Map<String, Object> restaurant = DBUtil.queryOne(
        "SELECT id, name FROM restaurants WHERE id=?",
        restaurantId
    );
    if (restaurant == null) throw new RuntimeException("Restaurant not found.");

    List<Map<String, Object>> items = DBUtil.query(
        "SELECT id, name, description, price, image_url, is_available, created_at " +
        "FROM menu_items WHERE restaurant_id=? ORDER BY created_at DESC",
        restaurantId
    );

    List<Map<String, Object>> allCategories = DBUtil.query(
        "SELECT id, name FROM categories ORDER BY name"
    );

    req.setAttribute("view", "adminMenu");
    req.setAttribute("restaurant", restaurant);
    req.setAttribute("menuItems", items);
    req.setAttribute("allCategories", allCategories);
  }

  private void showAdminOrders(HttpServletRequest req) {
    List<Map<String, Object>> orders = DBUtil.query(
        "SELECT o.id, o.total_amount, o.status, o.delivery_location, o.payment_method, o.payment_status, o.transaction_ref, o.created_at, " +
        "       u.name AS user_name, u.email AS user_email, " +
        "       r.name AS restaurant_name " +
        "FROM orders o " +
        "JOIN users u ON u.id=o.user_id " +
        "JOIN restaurants r ON r.id=o.restaurant_id " +
        "ORDER BY o.created_at DESC"
    );

    req.setAttribute("view", "adminOrders");
    req.setAttribute("orders", orders);
    req.setAttribute("adminStatuses", ADMIN_STATUSES);
  }

  private void adminAddRestaurant(HttpServletRequest req) {
    String name = safe(req.getParameter("name"), "").trim();
    String address = safe(req.getParameter("address"), "").trim();
    String imageUrl = safe(req.getParameter("image_url"), "").trim();

    if (name.length() < 2) throw new RuntimeException("Restaurant name required.");

    DBUtil.update(
        "INSERT INTO restaurants (name, address, image_url) VALUES (?,?,?)",
        name, address.isEmpty() ? null : address, imageUrl.isEmpty() ? null : imageUrl
    );
  }

  private void adminAddMenuItem(HttpServletRequest req) {
    int restaurantId = parseInt(req.getParameter("restaurantId"), -1);
    String name = safe(req.getParameter("name"), "").trim();
    String description = safe(req.getParameter("description"), "").trim();
    String priceStr = safe(req.getParameter("price"), "").trim();
    boolean isAvailable = "on".equals(req.getParameter("is_available"));

    if (restaurantId <= 0) throw new RuntimeException("restaurantId missing.");
    if (name.length() < 2) throw new RuntimeException("Menu item name required.");
    if (priceStr.isEmpty()) throw new RuntimeException("Price required.");

    BigDecimal price = new BigDecimal(priceStr);
    String imageUrl = safe(req.getParameter("image_url"), "").trim();
    Integer categoryId = null;
    String catStr = safe(req.getParameter("categoryId"), "").trim();
    if (!catStr.isEmpty()) {
      try {
        categoryId = Integer.parseInt(catStr);
      } catch (NumberFormatException ignored) {
      }
    }

    DBUtil.update(
        "INSERT INTO menu_items (restaurant_id, category_id, name, description, price, image_url, is_available) VALUES (?,?,?,?,?,?,?)",
        restaurantId,
        categoryId,
        name,
        description.isEmpty() ? null : description,
        price,
        imageUrl.isEmpty() ? null : imageUrl,
        isAvailable
    );
  }

  private void adminUpdateOrderStatus(HttpServletRequest req) {
    long orderId = Long.parseLong(safe(req.getParameter("orderId"), "0"));
    String status = safe(req.getParameter("status"), "");

    if (orderId <= 0) throw new RuntimeException("orderId missing.");
    if (status.isEmpty()) throw new RuntimeException("status missing.");

    DBUtil.update("UPDATE orders SET status=? WHERE id=?", status, orderId);
  }

  // ---------------- AUTH HELPERS ----------------

  private boolean requireLogged(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    HttpSession session = req.getSession();
    if (!isLoggedIn(session)) {
      req.setAttribute("view", "login");
      req.setAttribute("message", "Please login first.");
      forwardIndex(req, resp);
      return false;
    }
    return true;
  }

  private boolean requireAdmin(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    HttpSession session = req.getSession();
    if (!isAdmin(session)) {
      req.setAttribute("view", "login");
      req.setAttribute("message", "Admin only. Please login as admin.");
      forwardIndex(req, resp);
      return false;
    }
    return true;
  }

  // ---------------- SMALL HELPERS ----------------

  private static String safe(String s, String def) {
    return (s == null) ? def : s;
  }

  private static int parseInt(String s, int def) {
    try {
      return Integer.parseInt(s);
    } catch (Exception e) {
      return def;
    }
  }
}

