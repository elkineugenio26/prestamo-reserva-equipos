package edu.unit5.labloans.domain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Guardia de arquitectura (NFR-04/NFR-05): el dominio no importa frameworks
 * ni lee el reloj del sistema. Prueba sin framework ni mocks.
 */
class DomainPurityTest {

    private static final List<String> FORBIDDEN = List.of(
            "import org.springframework", "import jakarta.", "import javax.persistence",
            "import org.hibernate", "LocalDateTime.now()", "Instant.now()", "LocalDate.now()",
            "Clock.systemUTC()", "Clock.systemDefaultZone()");

    @Test
    void domainHasNoInfrastructureDependencies() throws IOException {
        Path domain = Path.of("src/main/java/edu/unit5/labloans/domain");
        try (Stream<Path> files = Files.walk(domain)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String code = Files.readString(file);
                for (String bad : FORBIDDEN) {
                    assertTrue(!code.contains(bad), file + " contiene '" + bad + "'");
                }
            }
        }
    }
}
