package com.zly.security;

import com.zly.user.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ZlyUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    public ZlyUserDetailsService(UserRepository users) { this.users = users; }
    @Override public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada."));
    }
}
