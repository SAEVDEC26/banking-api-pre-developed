package gt.edu.cunoc.banking.identity.infrastructure.persistence;

import gt.edu.cunoc.banking.identity.core.port.out.IUserRepository;
import gt.edu.cunoc.banking.identity.domain.AppUser;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class AppUserPersistenceAdapter implements IUserRepository {

    private final AppUserJpaRepository jpa;

    AppUserPersistenceAdapter(AppUserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return jpa.findByUsername(username).map(entity -> new AppUser(entity.getId(), entity.getUsername(),
            entity.getPasswordHash(), entity.getRole(), entity.getCustomerId()));
    }
}
