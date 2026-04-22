package com.fodd;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Statement;

public class DBInit {

  public static void main(String[] args) {
    try (Connection con = DBUtil.getConnection();
         Statement stmt = con.createStatement();
         BufferedReader br = new BufferedReader(new InputStreamReader(
             DBInit.class.getClassLoader().getResourceAsStream("schema.sql")))) {

      StringBuilder sql = new StringBuilder();
      String line;
      while ((line = br.readLine()) != null) {
        sql.append(line).append("\n");
      }

      // Split by semicolon and execute each statement
      String[] statements = sql.toString().split(";");
      for (String s : statements) {
        s = s.trim();
        if (!s.isEmpty()) {
          stmt.execute(s);
        }
      }

      System.out.println("Database initialized successfully.");
      printVerification(stmt);

    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private static void printVerification(Statement stmt) {
    try {
      String[] restaurants = {
          "Grill Land (Sai Kalpana Reddy, Maya Bazar St)",
          "Aryabhavan Hotel (Railway Station Road)",
          "New Gongura Family Restaurant (Near Kummaram Katta, Sharaf Bazar)",
          "Madina Arebin Mandi Restaurant (Nandyal Ongole Road)"
      };

      for (String rest : restaurants) {
        var rs = stmt.executeQuery("SELECT id FROM restaurants WHERE name='" + rest.replace("'", "''") + "'");
        if (rs.next()) {
          int rid = rs.getInt("id");
          var rsCount = stmt.executeQuery("SELECT COUNT(*) as cnt FROM menu_items WHERE restaurant_id=" + rid);
          rsCount.next();
          int menuCount = rsCount.getInt("cnt");
          System.out.println("Verified restaurant: " + rest + " (id=" + rid + "), menu items=" + menuCount);
          rsCount.close();
        } else {
          System.out.println("Missing restaurant: " + rest);
        }
        rs.close();
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }
}