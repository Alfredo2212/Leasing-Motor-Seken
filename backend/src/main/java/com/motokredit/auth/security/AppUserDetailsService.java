package com.motokredit.auth.security;

import com.motokredit.auth.repo.UserAccountRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AppUserDetailsService implements UserDetailsService {

  private final UserAccountRepository userAccountRepository;

  public AppUserDetailsService(UserAccountRepository userAccountRepository) {
    this.userAccountRepository = userAccountRepository;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    return userAccountRepository
        .findByUsername(username)
        .map(AppUserDetails::new)
        .orElseThrow(() -> new UsernameNotFoundException("User tidak ditemukan"));
  }
}
