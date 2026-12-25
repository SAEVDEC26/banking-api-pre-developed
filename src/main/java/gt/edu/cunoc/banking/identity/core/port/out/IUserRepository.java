package gt.edu.cunoc.banking.identity.core.port.out;

import gt.edu.cunoc.banking.identity.domain.AppUser;
import java.util.Optional;

public interface IUserRepository {

    Optional<AppUser> findByUsername(String username);

    AppUser save(AppUser user);
}
