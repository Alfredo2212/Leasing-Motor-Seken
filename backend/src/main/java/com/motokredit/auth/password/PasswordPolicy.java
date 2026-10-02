package com.motokredit.auth.password;

import com.motokredit.common.web.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Shared password policy: min 8, ≥1 upper, ≥1 lower, ≥1 digit, ≥1 symbol.
 */
public final class PasswordPolicy {

  public static final int MIN_LENGTH = 8;
  public static final String REQUIREMENTS_ID =
      "Password minimal 8 karakter, mengandung huruf besar, huruf kecil, angka, dan simbol";

  private PasswordPolicy() {
  }

  public static boolean isValid(String password) {
    if (password == null || password.length() < MIN_LENGTH) {
      return false;
    }
    boolean hasUpper = false;
    boolean hasLower = false;
    boolean hasDigit = false;
    boolean hasSymbol = false;
    for (int i = 0; i < password.length(); i++) {
      char c = password.charAt(i);
      if (Character.isUpperCase(c)) {
        hasUpper = true;
      } else if (Character.isLowerCase(c)) {
        hasLower = true;
      } else if (Character.isDigit(c)) {
        hasDigit = true;
      } else {
        hasSymbol = true;
      }
    }
    return hasUpper && hasLower && hasDigit && hasSymbol;
  }

  public static void requireValid(String password) {
    if (!isValid(password)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, REQUIREMENTS_ID);
    }
  }
}
