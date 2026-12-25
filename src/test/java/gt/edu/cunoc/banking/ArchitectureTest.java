package gt.edu.cunoc.banking;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.dependencies.Slice;

import java.util.List;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Reglas de arquitectura como pruebas: si alguien rompe un límite, la compilación sigue funcionando
 * pero esta prueba falla y dice qué clase lo rompió. Es una prueba unitaria: lee el bytecode, sin Spring.
 */
@AnalyzeClasses(packages = "gt.edu.cunoc.banking", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String ROOT = "gt.edu.cunoc.banking";
    private static final List<String> MODULES = List.of("customers", "accounts", "identity", "notifications",
            "reports", "audit");

    // 1. El dominio es Java puro.
    @ArchTest
    static final ArchRule domainIsPureJava = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "..usecases..", "..infrastructure..")
            .because("el dominio no conoce frameworks, casos de uso ni adaptadores");

    // 2. El núcleo de un caso de uso no conoce HTTP ni adaptadores.
    @ArchTest
    static final ArchRule useCaseCoreIgnoresHttpAndInfrastructure = noClasses()
            .that().resideInAPackage("..usecases..core..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..http..", "..infrastructure..", "org.springframework.http..", "org.springframework.web..",
                    "jakarta.servlet..", "jakarta.persistence..")
            .because("el caso de uso recibe un Command o Query y devuelve un Result, sin tipos HTTP ni JPA");

    // 3. Un slice no llama a otro slice (VSA).
    @ArchTest
    static final ArchRule slicesAreIndependent = slices()
            .matching(ROOT + ".(*).usecases.(*)..")
            .should().notDependOnEachOther()
            .because("cada caso de uso es una rebanada vertical independiente");

    // 4. Entre módulos solo se usa el contrato publicado en core.moduleapi.
    //    configuration es la raíz de composición: ensambla beans y puede ver todo.
    @ArchTest
    static void modulesAreReachedOnlyThroughTheirModuleApi(JavaClasses importedClasses) {
        for (String module : MODULES) {
            String modulePackage = ROOT + "." + module + "..";
            noClasses()
                    .that().resideOutsideOfPackages(modulePackage, ROOT + ".configuration..")
                    .should().dependOnClassesThat(resideInAPackage(modulePackage)
                            .and(not(resideInAPackage(ROOT + "." + module + ".core.moduleapi.."))))
                    .because("solo " + module + ".core.moduleapi es público para otros módulos; "
                            + "sus repositorios, puertos y adaptadores son internos")
                    .check(importedClasses);
        }
    }

    // 5. Sin ciclos entre módulos de negocio.
    @ArchTest
    static final ArchRule modulesAreFreeOfCycles = slices()
            .matching(ROOT + ".(*)..")
            .that(describe("are business modules", (Slice slice) -> MODULES.contains(slice.getNamePart(1))))
            .should().beFreeOfCycles();

    // 6. El núcleo compartido (errores, trazas) no conoce los módulos. shared.security consulta la
    //    propiedad de una cuenta, y lo hace por el moduleapi de accounts (regla 4).
    @ArchTest
    static final ArchRule sharedKernelIgnoresModules = noClasses()
            .that().resideInAPackage(ROOT + ".shared..")
            .and().resideOutsideOfPackage(ROOT + ".shared.security..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    MODULES.stream().map(module -> ROOT + "." + module + "..").toArray(String[]::new));

    // 7. Los contratos (puertos de salida y API de módulo) son interfaces con prefijo I.
    @ArchTest
    static final ArchRule contractsStartWithI = classes()
            .that().resideInAnyPackage("..core.port.out..", "..core.moduleapi..")
            .and().areInterfaces()
            .and().doNotHaveSimpleName("package-info")   // el compilador lo trata como una interfaz
            .should().haveSimpleNameStartingWith("I");
}
