package com.example.loginmonitor.security;

import com.example.loginmonitor.config.LdapProperties;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.ldap.support.LdapEncoder;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.naming.directory.SearchControls;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class LdapAuthenticationProvider implements AuthenticationProvider {
    private static final Logger log = LoggerFactory.getLogger(LdapAuthenticationProvider.class);
    private final LdapProperties properties;
    private final LdapContextSource contextSource;

    public LdapAuthenticationProvider(LdapProperties properties) {
        this.properties = properties;
        this.contextSource = new LdapContextSource();
        if (!properties.enabled()) {
            return;
        }
        if (properties.url() == null || properties.url().isBlank()
                || properties.searchBase() == null || properties.searchBase().isBlank()
                || properties.userSearchFilter() == null || properties.userSearchFilter().isBlank()) {
            throw new IllegalArgumentException(
                    "LDAP is enabled but app.ldap.url, app.ldap.search-base, and app.ldap.user-search-filter are required");
        }
        contextSource.setUrl(properties.url());
        contextSource.setBase(properties.searchBase());
        contextSource.setPooled(true);
        if (properties.bindDn() != null && !properties.bindDn().isBlank()) {
            contextSource.setUserDn(properties.bindDn());
            contextSource.setPassword(properties.bindPassword());
        }
        contextSource.afterPropertiesSet();
        String ldapUrl = properties.url().toLowerCase(Locale.ROOT);
        if (!ldapUrl.startsWith("ldap://") && !ldapUrl.startsWith("ldaps://")) {
            throw new IllegalArgumentException("LDAP URL must use ldap:// or ldaps://");
        }
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (!properties.enabled()) {
            throw new BadCredentialsException("LDAP authentication is not configured");
        }
        String username = authentication.getName();
        String password = authentication.getCredentials().toString();
        if (username.isBlank() || password.isBlank()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        String userFilter;
        try {
            String escapedUsername = LdapEncoder.filterEncode(username);
            userFilter = properties.userSearchFilter().replace("{0}", escapedUsername);
            if (properties.userDnTemplate() != null && !properties.userDnTemplate().isBlank()) {
                contextSource.getContext(bindUserDn(username), password).close();
            } else {
                SearchControls controls = new SearchControls();
                controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
                controls.setReturningAttributes(new String[] { "distinguishedName" });
                javax.naming.directory.DirContext context = contextSource.getReadOnlyContext();
                javax.naming.NamingEnumeration<javax.naming.directory.SearchResult> results =
                        context.search(properties.searchBase(), userFilter, controls);
                if (!results.hasMore()) {
                    context.close();
                    throw new BadCredentialsException("Invalid credentials");
                }
                String dn = results.next().getNameInNamespace();
                context.close();
                contextSource.getContext(dn, password).close();
            }
            contextSource.afterPropertiesSet();
        } catch (Exception ex) {
            log.warn("LDAP authentication failed for user {}: {}", username,
                    ex.getClass().getSimpleName() + ": " + ex.getMessage());
            throw new BadCredentialsException("Invalid credentials");
        }
        List<GrantedAuthority> authorities = resolveRoles(username);
        if (authorities.isEmpty()) {
            throw new BadCredentialsException("No configured monitoring role");
        }
        return new UsernamePasswordAuthenticationToken(username, null, authorities);
    }

    private String bindUserDn(String username) {
        if (properties.userDnTemplate() != null && !properties.userDnTemplate().isBlank()) {
            String escaped = username.replace("\\", "\\5c").replace("*", "\\2a")
                    .replace("(", "\\28").replace(")", "\\29").replace("\0", "\\00");
            return properties.userDnTemplate().replace("{0}", escaped);
        }
        throw new UnsupportedOperationException("Configure LDAP user-search instead of DN template");
    }

    private List<GrantedAuthority> resolveRoles(String username) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        if (properties.groupRoles() == null || properties.groupRoles().isEmpty()) {
            return authorities;
        }
        try {
            String escapedUsername = LdapEncoder.filterEncode(username);
            String filter = properties.userSearchFilter().replace("{0}", escapedUsername);
            SearchControls controls = new SearchControls();
            controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
            controls.setReturningAttributes(new String[] { properties.groupAttribute() });
            javax.naming.directory.DirContext context = contextSource.getReadOnlyContext();
            javax.naming.NamingEnumeration<javax.naming.directory.SearchResult> results =
                    context.search(properties.searchBase(), filter, controls);
            while (results.hasMore()) {
                javax.naming.directory.Attributes attributes = results.next().getAttributes();
                javax.naming.directory.Attribute groups =
                        attributes == null ? null : attributes.get(properties.groupAttribute());
                if (groups == null) continue;
                for (int i = 0; i < groups.size(); i++) {
                    String group = String.valueOf(groups.get(i));
                    String role = properties.groupRoles().entrySet().stream()
                            .filter(entry -> group.equalsIgnoreCase(entry.getKey())
                                    || group.toLowerCase(Locale.ROOT).contains(
                                        entry.getKey().toLowerCase(Locale.ROOT))
                                    || username.equalsIgnoreCase(entry.getKey()))
                            .map(Map.Entry::getValue)
                            .findFirst()
                            .orElse(null);
                    if (role != null) authorities.add(new SimpleGrantedAuthority(
                            role.startsWith("ROLE_") ? role : "ROLE_" + role));
                }
            }
            context.close();
        } catch (Exception ex) {
            return List.of();
        }
        return authorities.stream().distinct().toList();
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
