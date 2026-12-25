package gt.edu.cunoc.banking.shared.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Un CUSTOMER solo ve sus datos: su cliente viene en el claim customer_id del token.
final class ResourceOwnership {

    private ResourceOwnership() { }

    static boolean isTeller(Authentication caller) {
        return hasRole(caller, "ROLE_TELLER");
    }

    static boolean ownsCustomer(Authentication caller, String customerId) {
        return caller instanceof JwtAuthenticationToken token && hasRole(caller, "ROLE_CUSTOMER")
            && token.getToken().getClaim("customer_id") instanceof Number own
            && String.valueOf(own.longValue()).equals(customerId);
    }

    private static boolean hasRole(Authentication caller, String role) {
        return caller != null && AuthorityUtils.authorityListToSet(caller.getAuthorities()).contains(role);
    }
}
