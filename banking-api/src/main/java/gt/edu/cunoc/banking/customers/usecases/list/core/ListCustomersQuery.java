package gt.edu.cunoc.banking.customers.usecases.list.core;

public record ListCustomersQuery(String name, int page, int size, String sortProperty, boolean ascending) {
}
