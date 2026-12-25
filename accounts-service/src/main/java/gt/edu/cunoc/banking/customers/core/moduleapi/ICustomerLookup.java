package gt.edu.cunoc.banking.customers.core.moduleapi;


// Lo único que las cuentas necesitan saber de un cliente: si existe.
public interface ICustomerLookup {
    boolean existsById(Long id);
}
