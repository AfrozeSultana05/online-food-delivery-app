<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.*" %>
<%@ page import="com.fodd.WebUtil" %>
<%
  // Always load homepage through servlet so backend data is available.
  if (request.getAttribute("view") == null
      && request.getParameter("login") == null
      && request.getParameter("register") == null) {
    response.sendRedirect(request.getContextPath() + "/app?action=restaurants");
    return;
  }
%>
<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <title>Online Food Delivery App</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<header class="topbar">
  <div class="brand">Online Food Delivery App</div>
  <nav class="nav">
    <a href="${pageContext.request.contextPath}/app?action=restaurants">Restaurants</a>
    <a href="${pageContext.request.contextPath}/app?action=viewCart">
      Cart (<%= request.getAttribute("cartCount")==null ? 0 : request.getAttribute("cartCount") %>)
    </a>
    <a href="${pageContext.request.contextPath}/app?action=myOrders">My Orders</a>

    <%
      Map user = (Map) request.getAttribute("user");
      if (user != null) {
        String role = String.valueOf(user.get("role"));
        if ("ADMIN".equals(role)) {
    %>
          <a href="${pageContext.request.contextPath}/app?action=adminOrders">Admin</a>
    <%
        }
    %>
          <a href="${pageContext.request.contextPath}/app?action=logout">Logout</a>
    <%
      } else {
    %>
          <a href="${pageContext.request.contextPath}/index.jsp?login=1">Login</a>
    <%
      }
    %>
  </nav>
</header>

<main class="wrap">
  <%
    String view = (String) request.getAttribute("view");
    if (view == null) {
      if (request.getParameter("login") != null) view = "login";
      else if (request.getParameter("register") != null) view = "register";
      else view = "restaurants";
    }
    String message = (String) request.getAttribute("message");
    if (message != null) {
  %>
    <div class="alert"><%= message %></div>
  <%
    }
  %>

  <%
    if ("login".equals(view)) {
  %>
    <section class="card">
      <h2>Login</h2>
      <form method="post" action="${pageContext.request.contextPath}/app">
        <input type="hidden" name="action" value="login" />

        <label>Email</label>
        <input name="email" type="email" required />

        <label>Password</label>
        <input name="password" type="password" required />

        <button type="submit">Login</button>
      </form>
      <p class="muted">
        New here?
        <a href="${pageContext.request.contextPath}/index.jsp?register=1">Register</a>
      </p>
    </section>
  <%
    } else if ("register".equals(view)) {
  %>
    <section class="card">
      <h2>Register</h2>
      <form method="post" action="${pageContext.request.contextPath}/app">
        <input type="hidden" name="action" value="register" />

        <label>Name</label>
        <input name="name" type="text" required />

        <label>Email</label>
        <input name="email" type="email" required />

        <label>Password</label>
        <input name="password" type="password" required />

        <button type="submit">Create Account</button>
      </form>
      <p class="muted">
        Already have account?
        <a href="${pageContext.request.contextPath}/index.jsp?login=1">Login</a>
      </p>
    </section>
  <%
    } else if ("restaurants".equals(view)) {
      String ctxPath = request.getContextPath();
  %>
    <section class="landing-hero">
      <div class="landing-inner">
        <div class="landing-copy">
          <div class="landing-brand">Online Food Delivery App</div>
          <h1>Order food & groceries. Discover best restaurants.</h1>
          <p>Fast delivery to your door. Add to cart and track your order.</p>

          <form class="search-bar" method="get" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="restaurants" />

            <input
              class="search-location"
              name="delivery_location"
              type="text"
              placeholder="Enter your delivery location"
            />
            <input
              class="search-input"
              name="q"
              type="text"
              placeholder="Search for restaurant, item or more"
            />
            <button class="search-btn" type="submit">Search</button>
          </form>
        </div>

        <div class="landing-side">
          <img
            class="landing-side-img"
            src="https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=900&q=80"
            alt="Food banner"
          />
        </div>
      </div>

      <div class="promo-row">
        <%
          List featuredRestaurants = (List) request.getAttribute("featuredRestaurants");
          if (featuredRestaurants == null) featuredRestaurants = Collections.emptyList();
          if (featuredRestaurants.isEmpty()) {
        %>
          <div class="promo-card">
            <div class="promo-tag">FOOD DELIVERY</div>
            <div class="promo-title">Add restaurants from Admin panel</div>
            <div class="promo-sub">Backend data will appear here</div>
            <div class="promo-arrow">›</div>
            <img class="promo-img" src="https://images.unsplash.com/photo-1552566626-52f8b828add9?auto=format&fit=crop&w=600&q=80" alt="Promo" />
          </div>
        <%
          } else {
            for (Object frObj : featuredRestaurants) {
              Map fr = (Map) frObj;
        %>
          <a class="promo-card promo-link" href="${pageContext.request.contextPath}/app?action=menu&restaurantId=<%= fr.get("id") %>">
            <div class="promo-tag">FEATURED RESTAURANT</div>
            <div class="promo-title"><%= fr.get("name") %></div>
            <div class="promo-sub"><%= fr.get("address") %></div>
            <div class="promo-arrow">›</div>
            <img class="promo-img" src="<%= WebUtil.imageSrc(fr.get("image_url"), ctxPath, "https://images.unsplash.com/photo-1552566626-52f8b828add9?auto=format&fit=crop&w=600&q=80") %>" alt="" loading="lazy" decoding="async" />
          </a>
        <%
            }
          }
        %>
      </div>
    </section>

    <section class="categories">
      <h3 class="section-title">Order our best food options</h3>
      <div class="cat-grid">
        <%
          List categories = (List) request.getAttribute("categories");
          if (categories == null) categories = Collections.emptyList();

          for (Object o : categories) {
            Map c = (Map) o;
        %>
          <a class="cat" href="${pageContext.request.contextPath}/app?action=itemsByCategory&categoryId=<%= c.get("id") %>">
            <span class="cat-tile">
              <img class="cat-img" src="<%= WebUtil.imageSrc(c.get("image_url"), ctxPath, "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=400&q=80") %>" alt="" loading="lazy" decoding="async" />
              <span class="cat-name"><%= c.get("name") %></span>
            </span>
          </a>
        <%
          }
        %>
      </div>
    </section>

    <section class="grid">
      <%
        List restaurants = (List) request.getAttribute("restaurants");
        if (restaurants == null) restaurants = Collections.emptyList();

        if (restaurants.isEmpty()) {
      %>
        <div class="card">
          <h3>No restaurants found</h3>
          <p class="muted">Try another search keyword or add restaurants in Admin panel.</p>
        </div>
      <%
        } else {
          for (Object o : restaurants) {
            Map r = (Map) o;
            Object rating = r.get("rating");
            Object priceRange = r.get("price_range");
            Object typeLabel = r.get("type_label");
      %>
          <div class="restaurant-card">
            <img src="<%= WebUtil.imageSrc(r.get("image_url"), ctxPath, "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=900&q=80") %>" alt="" loading="lazy" decoding="async"/>
            <div class="restaurant-body">
              <h3><%= r.get("name") %></h3>
              <p class="restaurant-meta">
                <% if (rating != null) { %><span class="rating">★ <%= rating %></span><% } %>
                <% if (priceRange != null) { %><span class="muted"><%= priceRange %></span><% } %>
                <% if (typeLabel != null) { %><span class="muted"> · <%= typeLabel %></span><% } %>
              </p>
              <p class="muted"><%= r.get("address") %></p>
              <a class="btn small" href="${pageContext.request.contextPath}/app?action=menu&restaurantId=<%= r.get("id") %>">
                View Menu
              </a>
            </div>
          </div>
      <%
          }
        }
      %>
    </section>
  <%
    } else if ("menu".equals(view)) {
      Map restaurant = (Map) request.getAttribute("restaurant");
      List menuItems = (List) request.getAttribute("menuItems");
      String menuCtx = request.getContextPath();
  %>
    <section class="card restaurant-hero-card">
      <img class="restaurant-hero-img" src="<%= WebUtil.imageSrc(restaurant.get("image_url"), menuCtx, "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1200&q=80") %>" alt="" loading="eager" decoding="async"/>
      <h2><%= restaurant.get("name") %></h2>
      <p class="restaurant-meta">
        <% if (restaurant.get("rating") != null) { %><span class="rating">★ <%= restaurant.get("rating") %></span><% } %>
        <% if (restaurant.get("price_range") != null) { %><span class="muted"><%= restaurant.get("price_range") %></span><% } %>
        <% if (restaurant.get("type_label") != null) { %><span class="muted"> · <%= restaurant.get("type_label") %></span><% } %>
      </p>
      <p class="muted"><%= restaurant.get("address") %></p>
      <% if (restaurant.get("service_modes") != null) { %>
        <p class="muted small-services"><%= restaurant.get("service_modes") %></p>
      <% } %>
    </section>

    <section class="grid menu-items-grid">
      <%
        if (menuItems == null) menuItems = Collections.emptyList();
        for (Object o : menuItems) {
          Map mi = (Map) o;
          int id = ((Number) mi.get("id")).intValue();
          String itemName = String.valueOf(mi.get("name"));
          String desc = String.valueOf(mi.get("description"));
          Object priceObj = mi.get("price");
      %>
        <div class="menu-card">
          <img class="menu-item-img" src="<%= WebUtil.imageSrc(mi.get("image_url"), menuCtx, "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=900&q=80") %>" alt="" loading="lazy" decoding="async"/>
          <div class="menu-title">
            <h3><%= itemName %></h3>
            <div class="price">₹ <%= priceObj %></div>
          </div>
          <p class="muted"><%= desc %></p>

          <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="cartAdd" />
            <input type="hidden" name="menuItemId" value="<%= id %>" />
            <button type="submit">Add to Cart</button>
          </form>
        </div>
      <%
        }
      %>
    </section>
  <%
    } else if ("itemsByCategory".equals(view)) {
      Map category = (Map) request.getAttribute("category");
      List menuItems = (List) request.getAttribute("menuItems");
      String catCtx = request.getContextPath();
  %>
    <section class="card">
      <h2><%= category.get("name") %> Items</h2>
    </section>

    <section class="grid menu-items-grid">
      <%
        if (menuItems == null) menuItems = Collections.emptyList();
        for (Object o : menuItems) {
          Map mi = (Map) o;
          int id = ((Number) mi.get("id")).intValue();
          String itemName = String.valueOf(mi.get("name"));
          String desc = String.valueOf(mi.get("description"));
          Object priceObj = mi.get("price");
          String restaurantName = String.valueOf(mi.get("restaurant_name"));
          int restaurantId = ((Number) mi.get("restaurant_id")).intValue();
      %>
        <div class="menu-card">
          <img class="menu-item-img" src="<%= WebUtil.imageSrc(mi.get("image_url"), catCtx, "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=900&q=80") %>" alt="" loading="lazy" decoding="async"/>
          <div class="menu-title">
            <h3><%= itemName %></h3>
            <div class="price">₹ <%= priceObj %></div>
          </div>
          <p class="muted"><%= desc %></p>
          <p class="muted">From: <a href="${pageContext.request.contextPath}/app?action=menu&restaurantId=<%= restaurantId %>"><%= restaurantName %></a></p>

          <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="cartAdd" />
            <input type="hidden" name="menuItemId" value="<%= id %>" />
            <button type="submit">Add to Cart</button>
          </form>
        </div>
      <%
        }
      %>
    </section>
  <%
    } else if ("cart".equals(view) || "checkout".equals(view)) {
      Map restaurant = (Map) request.getAttribute("restaurant");
      List items = (List) request.getAttribute("items");
      Object totalAmount = request.getAttribute("totalAmount");
      String checkoutErr = (String) request.getAttribute("checkoutErr");
      if (checkoutErr == null) checkoutErr = "";
  %>
    <section class="card">
      <h2><%= restaurant != null ? restaurant.get("name") : "Cart" %></h2>
      <p class="muted">One restaurant per cart (delivery app rule).</p>
      <%
        if ("location".equals(checkoutErr)) {
      %>
      <div class="alert">Please enter your full delivery address (at least 10 characters), including area and landmark.</div>
      <%
        } else if ("long".equals(checkoutErr)) {
      %>
      <div class="alert">Delivery address is too long. Use at most 500 characters.</div>
      <%
        }
      %>
    </section>

    <section class="card">
      <table class="table">
        <thead>
        <tr>
          <th>Item</th>
          <th>Qty</th>
          <th>Price</th>
          <th>Line Total</th>
          <th>Action</th>
        </tr>
        </thead>
        <tbody>
        <%
          if (items == null) items = Collections.emptyList();
          if (items.isEmpty()) {
        %>
          <tr><td colspan="5" class="muted">Cart is empty.</td></tr>
        <%
          } else {
            for (Object o : items) {
              Map row = (Map) o;
        %>
          <tr>
            <td><strong><%= row.get("name") %></strong></td>
            <td>
              <form method="post" action="${pageContext.request.contextPath}/app" class="inline">
                <input type="hidden" name="action" value="cartUpdate" />
                <input type="hidden" name="menuItemId" value="<%= row.get("menuItemId") %>" />
                <input class="qty" type="number" name="qty" min="1" value="<%= row.get("qty") %>" />
                <button type="submit" class="linkbtn">Update</button>
              </form>
            </td>
            <td>₹ <%= row.get("price") %></td>
            <td>₹ <%= row.get("lineTotal") %></td>
            <td>
              <form method="post" action="${pageContext.request.contextPath}/app">
                <input type="hidden" name="action" value="cartRemove" />
                <input type="hidden" name="menuItemId" value="<%= row.get("menuItemId") %>" />
                <button class="danger" type="submit">Remove</button>
              </form>
            </td>
          </tr>
        <%
            }
          }
        %>
        </tbody>
      </table>

      <div class="totals">
        <div>Total: <strong>₹ <%= totalAmount %></strong></div>
        <div class="row">
          <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="cartClear" />
            <button type="submit" class="secondary">Clear Cart</button>
          </form>

          <%
            if ("cart".equals(view)) {
          %>
              <a class="btn" href="${pageContext.request.contextPath}/app?action=checkout">Checkout</a>
          <%
            } else {
          %>
              <form method="post" action="${pageContext.request.contextPath}/app">
                <input type="hidden" name="action" value="placeOrder" />
                <label>Delivery location <span class="muted">(required)</span></label>
                <textarea name="deliveryLocation" required minlength="10" maxlength="500" rows="3" placeholder="House/flat no., street, area, landmark, city, PIN code"></textarea>
                <label>Payment Method</label>
                <select name="paymentMethod" required>
                  <option value="COD">Cash on Delivery</option>
                  <option value="UPI">UPI</option>
                  <option value="CARD">Card</option>
                </select>
                <input name="transactionRef" type="text" placeholder="UPI/Card reference (optional)" />
                <button type="submit" class="btn">Pay & Place Order</button>
              </form>
          <%
            }
          %>
        </div>
      </div>
    </section>
  <%
    } else if ("myOrders".equals(view)) {
      List orders = (List) request.getAttribute("orders");
      String orderMsg = (String) request.getAttribute("orderMsg");
      if (orderMsg == null) orderMsg = "";
      Boolean justPlaced = (Boolean) request.getAttribute("justPlaced");
      if (justPlaced == null) justPlaced = Boolean.FALSE;
  %>
    <section class="card">
      <h2>My Orders</h2>
      <p class="muted">Track each order below. Flow: Placed → Accepted → Preparing → On the way → Delivered. You can cancel while Placed or Accepted.</p>
      <p style="margin:12px 0;">
        <a class="btn" href="${pageContext.request.contextPath}/app?action=restaurants">Continue shopping</a>
      </p>
      <%
        if (justPlaced.booleanValue()) {
      %>
      <div class="alert">Your order was placed. Keep it as is, continue shopping above, or cancel it below if it has not moved to PACKED yet.</div>
      <%
        }
        if ("cancelled".equals(orderMsg)) {
      %>
      <div class="alert">Order cancelled successfully.</div>
      <%
        } else if ("cannotcancel".equals(orderMsg)) {
      %>
      <div class="alert">This order can no longer be cancelled (only PLACED or ACCEPTED orders can be cancelled).</div>
      <%
        } else if ("forbidden".equals(orderMsg) || "notfound".equals(orderMsg) || "invalid".equals(orderMsg)) {
      %>
      <div class="alert">Could not cancel that order. Please try again from My Orders.</div>
      <%
        }
      %>
      <table class="table orders-table">
        <thead>
        <tr>
          <th>Order ID</th>
          <th>Restaurant</th>
          <th>Total</th>
          <th>Status</th>
          <th>Payment</th>
          <th>Ordered</th>
          <th>Actions</th>
        </tr>
        </thead>
        <tbody>
        <%
          if (orders == null) orders = Collections.emptyList();
          if (orders.isEmpty()) {
        %>
          <tr><td colspan="7" class="muted">No orders yet.</td></tr>
        <%
          } else {
            String[] trackKeys = {"PLACED", "ACCEPTED", "PACKED", "OUT_FOR_DELIVERY", "DELIVERED"};
            String[] trackLabels = {"Placed", "Accepted", "Preparing", "On the way", "Delivered"};
            for (Object o : orders) {
              Map orow = (Map) o;
              String st = String.valueOf(orow.get("status"));
              boolean canCancel = "PLACED".equals(st) || "ACCEPTED".equals(st);
              boolean cancelled = "CANCELLED".equals(st);
              Object dlocObj = orow.get("delivery_location");
              String dlocRaw = WebUtil.toStr(dlocObj);
              String dlocSafe = dlocRaw == null ? "" : WebUtil.escapeHtmlAttr(dlocRaw);
              int curStep = -1;
              if (!cancelled) {
                for (int ti = 0; ti < trackKeys.length; ti++) {
                  if (trackKeys[ti].equals(st)) {
                    curStep = ti;
                    break;
                  }
                }
              }
        %>
          <tr>
            <td><%= orow.get("id") %></td>
            <td><%= orow.get("restaurant_name") %></td>
            <td>₹ <%= orow.get("total_amount") %></td>
            <td><strong><%= orow.get("status") %></strong></td>
            <td>
              <strong><%= orow.get("payment_method") %></strong>
              <div class="muted"><%= orow.get("payment_status") %></div>
              <%
                Object txn = orow.get("transaction_ref");
                if (txn != null && String.valueOf(txn).trim().length() > 0) {
              %>
                <div class="muted">Ref: <%= txn %></div>
              <%
                }
              %>
            </td>
            <td><%= orow.get("created_at") %></td>
            <td>
              <%
                if (canCancel) {
              %>
              <form method="post" action="${pageContext.request.contextPath}/app" style="display:inline;">
                <input type="hidden" name="action" value="cancelOrder" />
                <input type="hidden" name="orderId" value="<%= orow.get("id") %>" />
                <button type="submit" class="btn small secondary" onclick="return confirm('Cancel this order?');">Cancel order</button>
              </form>
              <%
                } else {
              %>
              <span class="muted">—</span>
              <%
                }
              %>
            </td>
          </tr>
          <tr class="order-detail-row">
            <td colspan="7">
              <div class="order-delivery"><strong>Deliver to:</strong>
                <% if (dlocSafe.length() > 0) { %><%= dlocSafe %><% } else { %><span class="muted">Not on file</span><% } %>
              </div>
              <%
                if (cancelled) {
              %>
              <div class="order-track order-track-cancelled">This order was cancelled.</div>
              <%
                } else if (curStep < 0) {
              %>
              <div class="order-track muted">Status “<%= WebUtil.escapeHtmlAttr(st) %>” — track steps update as the restaurant processes your order.</div>
              <%
                } else {
              %>
              <div class="order-track" aria-label="Order tracking">
                <%
                  for (int si = 0; si < trackLabels.length; si++) {
                    String stepClass = "order-track-step";
                    if (si < curStep) stepClass += " done";
                    else if (si == curStep) stepClass += " current";
                    else stepClass += " pending";
                %>
                <div class="<%= stepClass %>">
                  <span class="order-track-dot"></span>
                  <span class="order-track-label"><%= trackLabels[si] %></span>
                </div>
                <%
                  }
                %>
              </div>
              <%
                }
                Object upd = orow.get("updated_at");
                if (upd != null && String.valueOf(upd).trim().length() > 0) {
              %>
              <div class="muted order-updated">Last status update: <%= upd %></div>
              <%
                }
              %>
            </td>
          </tr>
        <%
            }
          }
        %>
        </tbody>
      </table>
    </section>
  <%
    } else if ("adminRestaurants".equals(view)) {
      List restaurants = (List) request.getAttribute("restaurants");
  %>
    <section class="card">
      <h2>Admin: Add Restaurant</h2>
      <form method="post" action="${pageContext.request.contextPath}/app">
        <input type="hidden" name="action" value="adminAddRestaurant" />

        <label>Name</label><input name="name" required />
        <label>Address</label><input name="address" />
        <label>Image URL</label><input name="image_url" />
        <button type="submit">Add Restaurant</button>
      </form>
    </section>

    <section class="card">
      <h2>All Restaurants</h2>
      <table class="table">
        <thead><tr><th>ID</th><th>Name</th><th>Address</th><th>Menu</th></tr></thead>
        <tbody>
        <%
          if (restaurants == null) restaurants = Collections.emptyList();
          for (Object o : restaurants) {
            Map r = (Map) o;
        %>
          <tr>
            <td><%= r.get("id") %></td>
            <td><%= r.get("name") %></td>
            <td class="muted"><%= r.get("address") %></td>
            <td>
              <a class="btn small" href="${pageContext.request.contextPath}/app?action=adminMenu&restaurantId=<%= r.get("id") %>">
                Manage Menu
              </a>
            </td>
          </tr>
        <%
          }
        %>
        </tbody>
      </table>
    </section>
  <%
    } else if ("adminMenu".equals(view)) {
      Map restaurant = (Map) request.getAttribute("restaurant");
      List items = (List) request.getAttribute("menuItems");
      String adminCtx = request.getContextPath();
  %>
    <section class="card">
      <h2>Admin: Menu for <%= restaurant.get("name") %></h2>
      <form method="post" action="${pageContext.request.contextPath}/app">
        <input type="hidden" name="action" value="adminAddMenuItem" />
        <input type="hidden" name="restaurantId" value="<%= restaurant.get("id") %>" />

        <label>Item Name</label><input name="name" required />
        <label>Description</label><input name="description" />
        <label>Price</label><input name="price" type="number" step="0.01" required />
        <label>Image URL (internet)</label><input name="image_url" type="url" placeholder="https://images.unsplash.com/..." />

        <label>Category (optional)</label>
        <select name="categoryId">
          <option value="">— None —</option>
          <%
            List allCategories = (List) request.getAttribute("allCategories");
            if (allCategories == null) allCategories = Collections.emptyList();
            for (Object co : allCategories) {
              Map cat = (Map) co;
          %>
            <option value="<%= cat.get("id") %>"><%= cat.get("name") %></option>
          <%
            }
          %>
        </select>

        <label class="inline-label">
          <input type="checkbox" name="is_available" checked />
          Available
        </label>

        <button type="submit">Add Menu Item</button>
      </form>
    </section>

    <section class="card">
      <h2>Menu Items</h2>
      <table class="table">
        <thead><tr><th>ID</th><th>Image</th><th>Name</th><th>Price</th><th>Available</th></tr></thead>
        <tbody>
        <%
          if (items == null) items = Collections.emptyList();
          for (Object o : items) {
            Map mi = (Map) o;
            String adminImg = WebUtil.toStr(mi.get("image_url"));
        %>
          <tr>
            <td><%= mi.get("id") %></td>
            <td>
              <% if (adminImg != null) { %>
                <img class="admin-thumb" src="<%= WebUtil.imageSrc(mi.get("image_url"), adminCtx, "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=200&q=80") %>" alt="" loading="lazy" decoding="async" />
              <% } else { %>
                <span class="muted">—</span>
              <% } %>
            </td>
            <td><%= mi.get("name") %></td>
            <td>₹ <%= mi.get("price") %></td>
            <td><%= mi.get("is_available") %></td>
          </tr>
        <%
          }
        %>
        </tbody>
      </table>
    </section>
  <%
    } else if ("adminOrders".equals(view)) {
      List orders = (List) request.getAttribute("orders");
      List statuses = (List) request.getAttribute("adminStatuses");
  %>
    <section class="card">
      <h2>Admin: Manage Orders</h2>
      <p class="muted">Update order status like a real delivery system.</p>

      <table class="table">
        <thead>
        <tr>
          <th>Order ID</th>
          <th>User</th>
          <th>Restaurant</th>
          <th>Deliver to</th>
          <th>Total</th>
          <th>Status</th>
          <th>Payment</th>
          <th>Update</th>
        </tr>
        </thead>
        <tbody>
        <%
          if (orders == null) orders = Collections.emptyList();
          for (Object o : orders) {
            Map orow = (Map) o;
            long orderId = ((Number) orow.get("id")).longValue();
        %>
          <tr>
            <td><%= orderId %></td>
            <td>
              <%= orow.get("user_name") %><br/>
              <span class="muted"><%= orow.get("user_email") %></span>
            </td>
            <td><%= orow.get("restaurant_name") %></td>
            <td class="admin-delivery-cell"><%
              String adloc = WebUtil.toStr(orow.get("delivery_location"));
              if (adloc != null) {
                String shortLoc = adloc.length() > 48 ? adloc.substring(0, 45) + "…" : adloc;
            %><span title="<%= WebUtil.escapeHtmlAttr(adloc) %>"><%= WebUtil.escapeHtmlAttr(shortLoc) %></span><%
              } else {
            %><span class="muted">—</span><%
              }
            %></td>
            <td>₹ <%= orow.get("total_amount") %></td>
            <td><strong><%= orow.get("status") %></strong></td>
            <td>
              <strong><%= orow.get("payment_method") %></strong>
              <div class="muted"><%= orow.get("payment_status") %></div>
              <%
                Object atxn = orow.get("transaction_ref");
                if (atxn != null && String.valueOf(atxn).trim().length() > 0) {
              %>
                <div class="muted">Ref: <%= atxn %></div>
              <%
                }
              %>
            </td>
            <td>
              <form method="post" action="${pageContext.request.contextPath}/app">
                <input type="hidden" name="action" value="adminUpdateOrderStatus" />
                <input type="hidden" name="orderId" value="<%= orderId %>" />
                <select name="status">
                  <%
                    if (statuses != null) {
                      for (Object st : statuses) {
                  %>
                    <option value="<%= st %>"><%= st %></option>
                  <%
                      }
                    }
                  %>
                </select>
                <button type="submit" class="linkbtn">Update</button>
              </form>
            </td>
          </tr>
        <%
          }
        %>
        </tbody>
      </table>
      <div class="row">
        <a class="btn secondary" href="${pageContext.request.contextPath}/app?action=adminRestaurants">Add Restaurant</a>
      </div>
    </section>
  <%
    } else {
  %>
    <section class="card">
      <h2>Welcome to Online Food Delivery App</h2>
      <a class="btn" href="${pageContext.request.contextPath}/app?action=restaurants">Go to Restaurants</a>
    </section>
  <%
    }
  %>
</main>

<footer class="foot">
  <div>Online Food Delivery App (JSP + Servlets + JDBC + MySQL)</div>
</footer>
</body>
</html>

