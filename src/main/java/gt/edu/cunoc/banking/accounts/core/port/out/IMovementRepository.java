package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.domain.Movement;

public interface IMovementRepository {

    Movement save(Movement movement);
}
