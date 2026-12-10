package br.ufscar.pescd.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RoleRedirectService {

    private static final String DEFAULT_REDIRECT = "/dashboard";

    // A ordem define a prioridade quando o usuário tem mais de um perfil.
    private static final Map<String, String> REDIRECT_BY_ROLE = new LinkedHashMap<>();

    static {
        REDIRECT_BY_ROLE.put("ROLE_ADMIN", "/admin/users");
        REDIRECT_BY_ROLE.put("ROLE_SECRETARIO", "/secretary/offers");
        REDIRECT_BY_ROLE.put("ROLE_PROFESSOR", "/dashboard/professor");
        REDIRECT_BY_ROLE.put("ROLE_ALUNO", "/aluno/ofertas");
    }

    public String resolveRedirectPath(Collection<? extends GrantedAuthority> authorities) {
        Set<String> authoritySet = authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return REDIRECT_BY_ROLE.entrySet().stream()
                .filter(entry -> authoritySet.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(DEFAULT_REDIRECT);
    }
}
