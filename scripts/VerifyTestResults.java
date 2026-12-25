import java.nio.file.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** Reject zero, skipped, absent or failed required integration tests. JDK 17 only. */
class VerifyTestResults {
    public static void main(String[] args) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Set<String> required = new HashSet<>(List.of(
                "persistsAndRetrievesUserAfterClearingPersistenceContext",
                "findsOnlyTheRequestedUsername", "enforcesExistingUniqueUsernameConstraint",
                "updatesWalletAndQueriesByActualUserRelationship",
                "verifiesRealPostgreSql14AndDedicatedDatabase"));
        int total = 0, failed = 0, errors = 0, skipped = 0;
        boolean identity = false;
        try (var files = Files.list(Path.of("build/test-results/test"))) {
            for (Path path : files.filter(p -> p.getFileName().toString().matches("TEST-.*\\.xml")).toList()) {
                var document = factory.newDocumentBuilder().parse(path.toFile());
                Element suite = document.getDocumentElement();
                total += Integer.parseInt(suite.getAttribute("tests"));
                failed += Integer.parseInt(suite.getAttribute("failures"));
                errors += Integer.parseInt(suite.getAttribute("errors"));
                skipped += Integer.parseInt(suite.getAttribute("skipped"));
                if (suite.getAttribute("name").endsWith(".PostgreSqlRepositoryIntegrationTest")) {
                    var cases = suite.getElementsByTagName("testcase");
                    for (int i = 0; i < cases.getLength(); i++) {
                        var test = (Element) cases.item(i);
                        if (test.getElementsByTagName("skipped").getLength() == 0
                                && test.getElementsByTagName("failure").getLength() == 0
                                && test.getElementsByTagName("error").getLength() == 0) {
                            required.remove(test.getAttribute("name").replace("()", ""));
                        }
                    }
                    identity |= suite.getTextContent().contains("POSTGRES_VERIFIED product=PostgreSQL major=14");
                }
            }
        }
        System.out.printf("TEST_TOTAL=%d PASSED=%d FAILURES=%d ERRORS=%d SKIPPED=%d%n",
                total, total - failed - errors - skipped, failed, errors, skipped);
        if (total < 6 || failed != 0 || errors != 0 || skipped != 0 || !required.isEmpty() || !identity) {
            throw new IllegalStateException("Required PostgreSQL integration evidence missing or unsuccessful: " + required);
        }
        System.out.println("REQUIRED_POSTGRES_INTEGRATION_TESTS=5 STATUS=PASS");
    }
}
