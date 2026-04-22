package com.fodd;

import java.io.InputStream;
import java.sql.*;
import java.util.*;
import java.util.Locale;

public class DBUtil {

  private static final Properties props = new Properties();

  static {
    try (InputStream is = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
      if (is == null) {
        throw new RuntimeException("db.properties not found. Ensure src/main/resources/db.properties exists.");
      }
      props.load(is);
    } catch (Exception e) {
      throw new RuntimeException("Failed to load db.properties: " + e.getMessage(), e);
    }
  }

  public static Connection getConnection() throws SQLException {
    String host = props.getProperty("db.host", "localhost");
    String port = props.getProperty("db.port", "3306");
    String dbName = props.getProperty("db.name", "fodd_delivery");
    String user = props.getProperty("db.user", "root");
    String pass = props.getProperty("db.password", "");

    String url = "jdbc:h2:~/fodd_delivery;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=MySQL";

    try {
      Class.forName("org.h2.Driver");
    } catch (ClassNotFoundException e) {
      throw new SQLException("H2 JDBC Driver not found", e);
    }

    return DriverManager.getConnection(url, user, pass);
  }

  private static void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
    for (int i = 0; i < params.size(); i++) {
      Object p = params.get(i);
      int idx = i + 1;

      if (p == null) ps.setObject(idx, null);
      else if (p instanceof Integer) ps.setInt(idx, (Integer) p);
      else if (p instanceof Long) ps.setLong(idx, (Long) p);
      else if (p instanceof Boolean) ps.setBoolean(idx, (Boolean) p);
      else if (p instanceof java.math.BigDecimal) ps.setBigDecimal(idx, (java.math.BigDecimal) p);
      else ps.setString(idx, String.valueOf(p));
    }
  }

  public static int update(String sql, Object... params) {
    try (Connection con = getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
      bindParams(ps, paramsToList(params));
      return ps.executeUpdate();
    } catch (SQLException e) {
      String msg = (e.getMessage() == null) ? "" : e.getMessage().toLowerCase();
      String s = (sql == null) ? "" : sql.trim().toLowerCase();

      // Schema-migration statements may be re-run; ignore harmless duplicates.
      // H2: "Duplicate column name", MySQL: "Duplicate column name" / "Duplicate column"
      if (s.startsWith("alter table") && s.contains("add column")
          && (msg.contains("duplicate column") || msg.contains("already exists"))) {
        return 0;
      }

      throw new RuntimeException(e);
    }
  }

  public static long insertAndGetId(String sql, Object... params) {
    try (Connection con = getConnection();
         PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      bindParams(ps, paramsToList(params));
      ps.executeUpdate();
      try (ResultSet rs = ps.getGeneratedKeys()) {
        if (rs.next()) return rs.getLong(1);
      }
      return -1;
    } catch (SQLException e) {
      throw new RuntimeException(e);
    }
  }

  public static List<Map<String, Object>> query(String sql, Object... params) {
    try (Connection con = getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
      bindParams(ps, paramsToList(params));

      try (ResultSet rs = ps.executeQuery()) {
        List<Map<String, Object>> out = new ArrayList<>();
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount(); 
        while (rs.next()) {
          Map<String, Object> row = new HashMap<>();
          for (int i = 1; i <= cols; i++) {
            String col = md.getColumnLabel(i);
            Object val = rs.getObject(i);
            // Keep original key and lowercase key to avoid DB-specific casing issues
            // (H2 often returns uppercase labels; JSP/servlet code uses lowercase keys).
            row.put(col, val);
            row.put(col.toLowerCase(Locale.ROOT), val);
          }
          out.add(row);
        }
        return out;
      }
    } catch (SQLException e) {
      throw new RuntimeException(e);
    }
  }

  public static Map<String, Object> queryOne(String sql, Object... params) {
    List<Map<String, Object>> rows = query(sql, params);
    return rows.isEmpty() ? null : rows.get(0);
  }

  private static List<Object> paramsToList(Object... params) {
    if (params == null) return Collections.emptyList();
    return Arrays.asList(params);
  }
}

