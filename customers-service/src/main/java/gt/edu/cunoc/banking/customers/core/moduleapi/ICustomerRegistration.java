package gt.edu.cunoc.banking.customers.core.moduleapi;

// Contrato para registrar un cliente desde otro módulo (identity, en el autorregistro). Aplica las mismas
// reglas que el alta en ventanilla: lanza la misma excepción si el correo ya existe.
public interface ICustomerRegistration {

    CustomerSummary register(String name, String email);
}
