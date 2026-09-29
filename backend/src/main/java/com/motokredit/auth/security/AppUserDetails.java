package com.motokredit.auth.security;

import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class AppUserDetails implements UserDetails {

  private final UserAccount user;

  public AppUserDetails(UserAccount user) {
    this.user = user;
  }

  public UserAccount getUser() {
    return user;
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    if (user.isSa()) {
      return List.of(new SimpleGrantedAuthority("ROLE_SA"));
    }
    return List.of(new SimpleGrantedAuthority("ROLE_USER"));
  }

  @Override
  public String getPassword() {
    return user.getPasswordHash();
  }

  @Override
  public String getUsername() {
    return user.getUsername();
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return user.getAccountStatus() != AccountStatus.LOCKED;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return user.getAccountStatus() == AccountStatus.ACTIVE;
  }
}
