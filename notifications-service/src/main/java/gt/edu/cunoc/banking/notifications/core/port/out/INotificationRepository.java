package gt.edu.cunoc.banking.notifications.core.port.out;

import gt.edu.cunoc.banking.notifications.core.readmodel.NotificationPage;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import gt.edu.cunoc.banking.notifications.domain.NotificationStatus;
import java.time.Instant;
import java.util.Optional;

public interface INotificationRepository {

    Notification save(Notification notification);

    // El siguiente aviso pendiente cuya hora ya llegó. Lo bloquea y salta los que otra instancia tenga
    // bloqueados: dos instancias no envían el mismo correo.
    Optional<Notification> lockNextDue(Instant now);

    // recipient o status null: sin ese filtro. Del más reciente al más antiguo.
    NotificationPage find(String recipient, NotificationStatus status, int page, int size);
}
