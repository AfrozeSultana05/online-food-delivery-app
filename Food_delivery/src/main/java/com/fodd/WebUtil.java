package com.fodd;

import java.sql.Clob;
import java.sql.SQLException;

/** Helpers for safe JSP output (image URLs, HTML attributes). */
public final class WebUtil {

  private WebUtil() {}

  /** Normalize DB value to trimmed string or null. */
  public static String toStr(Object o) {
    if (o == null) return null;
    try {
      if (o instanceof String s) {
        s = s.trim();
        return s.isEmpty() ? null : s;
      }
      if (o instanceof Clob c) {
        long len = c.length();
        if (len <= 0) return null;
        int n = (int) Math.min(len, 8_000);
        String s = c.getSubString(1, n).trim();
        return s.isEmpty() ? null : s;
      }
    } catch (SQLException ignored) {
      return null;
    }
    String s = String.valueOf(o).trim();
    if (s.isEmpty() || "null".equalsIgnoreCase(s)) return null;
    return s;
  }

  public static String escapeHtmlAttr(String s) {
    if (s == null) return "";
    return s.replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
        .replace("<", "&lt;");
  }

  /**
   * Builds a safe {@code src} value: resolves app-relative paths with {@code contextPath}, escapes for HTML.
   */
  public static String imageSrc(Object rawUrl, String contextPath, String fallbackAbsoluteUrl) {
    String cp = contextPath == null ? "" : contextPath;
    String u = toStr(rawUrl);
    if (u == null) {
      return escapeHtmlAttr(fallbackAbsoluteUrl != null ? fallbackAbsoluteUrl : "");
    }

    String resolved;
    if (u.startsWith("//") || u.startsWith("http://") || u.startsWith("https://")) {
      resolved = u;
    } else if (u.startsWith("/")) {
      if (!cp.isEmpty() && !"/".equals(cp) && !u.startsWith(cp)) {
        resolved = cp + u;
      } else {
        resolved = u;
      }
    } else {
      String base = cp.endsWith("/") ? cp.substring(0, cp.length() - 1) : cp;
      resolved = base + "/" + u;
    }

    return escapeHtmlAttr(resolved);
  }
}
