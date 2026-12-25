package gt.edu.cunoc.banking.identity.infrastructure.persistence;

import gt.edu.cunoc.banking.identity.core.exception.UsernameTakenException;
import gt.edu.cunoc.banking.identity.core.port.out.IUserRepository;
import gt.edu.cunoc.banking.identity.domain.AppUser;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
class AppUserPersistenceAdapter implements IUserRepository {

    private final AppUserJpaRepository jpa;

    AppUserPersistenceAdapter(AppUserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return jpa.findByUsername(username).map(AppUserPersistenceAdapter::toDomain);
    }

    // Se escribe de inmediato para detectar aquí un usuario repetido por dos registros simultáneos.
    @Override
    public AppUser save(AppUser user) {
        try {
            return toDomain(jpa.saveAndFlush(new AppUserJpaEntity(user)));
        } catch (DataIntegrityViolationException ex) {
            throw new UsernameTakenException();
        }
    }

    private static AppUser toDomain(AppUserJpaEntity entity) {
        return new AppUser(entity.getId(), entity.getUsername(), entity.getPasswordHash(), entity.getRole(),
            entity.getCustomerId());
    }
}
