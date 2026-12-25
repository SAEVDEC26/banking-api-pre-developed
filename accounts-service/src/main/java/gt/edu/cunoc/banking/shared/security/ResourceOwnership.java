package gt.edu.cunoc.banking.shared.security;

import gt.edu.cunoc.banking.accounts.core.moduleapi.IAccountLookup;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

// Reglas de dueño: un CUSTOMER solo ve sus datos. El cliente viene en el claim customer_id del token;
// la cuenta se comprueba con el contrato público de accounts (IAccountLookup).
@Component
public class ResourceOwnership {

    private final IAccountLookup accounts;

    ResourceOwnership(IAccountLookup accounts) {
        this.accounts = accounts;
    }

    public boolean isTeller(Authentication caller) {
        return hasRole(caller, "ROLE_TELLER");
    }

    public boolean ownsCustomer(Authentication caller, String customerId) {
        Long own = customerIdOf(caller);
        return own != null && own.toString().equals(customerId);
    }

    public boolean ownsCustomer(Authentication caller, Long customerId) {
        return customerId != null && ownsCustomer(caller, customerId.toString());
    }

    public boolean ownsAccount(Authentication caller, Long accountId) {
        Long own = customerIdOf(caller);
        return own != null && accountId != null && accounts.findSummariesByCustomerId(own).stream()
            .anyMatch(account -> account.id().equals(accountId));
    }

    public boolean ownsAccount(Authentication caller, String accountId) {
        try {
            return ownsAccount(caller, Long.valueOf(accountId));
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private static Long customerIdOf(Authentication caller) {
        if (caller instanceof JwtAuthenticationToken token && hasRole(caller, "ROLE_CUSTOMER")
                && token.getToken().getClaim("customer_id") instanceof Number id) {
            return id.longValue();
        }
        return null;
    }

    private static boolean hasRole(Authentication caller, String role) {
        return caller != null && AuthorityUtils.authorityListToSet(caller.getAuthorities()).contains(role);
    }
}
