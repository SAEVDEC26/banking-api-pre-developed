package gt.edu.cunoc.banking.identity.core.port.out;

import gt.edu.cunoc.banking.identity.domain.AppUser;

// El núcleo pide "un token para este usuario"; el formato (JWT firmado) es del adaptador.
public interface ITokenIssuer {

    IssuedToken issue(AppUser user);
}
