package com.example.loginmonitor.security;

import com.example.loginmonitor.config.DemoProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DemoAuthenticationProvider implements AuthenticationProvider {
    private final DemoProperties properties;

    public DemoAuthenticationProvider(DemoProperties properties) {
        this.properties = properties;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (!properties.enabled()) {
            throw new BadCredentialsException("Demo authentication is disabled");
        }
        String username = authentication.getName();
        String password = String.valueOf(authentication.getCredentials());
        if (!properties.username().equals(username) || !properties.password().equals(password)) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority("ROLE_MONITOR")));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
