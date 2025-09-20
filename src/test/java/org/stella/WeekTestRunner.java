package org.stella;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Dynamic test runner for Stella week-based test suites.
 * 
 * Usage examples:
 * - Run week-2 tests: mvn test -Dtest=WeekTestRunner -Dweek=week-2
 * - Run week-3 tests: mvn test -Dtest=WeekTestRunner -Dweek=week-3
 * - Run all weeks: mvn test -Dtest=WeekTestRunner
 */
class WeekTestRunner {

    private static final String TEST_RESULTS_DIR = "test_results";
    private static final String WELL_TYPED_DIR = "well-typed";
    private static final String ILL_TYPED_DIR = "ill-typed";

    /**
     * Get the week parameter from system properties or default to all weeks
     */
    private static String getWeekParameter() {
        String week = System.getProperty("week");
        if (week == null || week.isEmpty()) {
            return "all"; // Run all weeks if no specific week is specified
        }
        return week;
    }

    /**
     * Get all available weeks from test_results directory
     */
    private static List<String> getAvailableWeeks() {
        try {
            Path testResultsPath = Paths.get(TEST_RESULTS_DIR);
            if (!Files.exists(testResultsPath)) {
                System.err.println("Warning: test_results directory not found. Run classify_tests.sh first.");
                return Collections.emptyList();
            }
            
            return Files.list(testResultsPath)
                    .filter(Files::isDirectory)
                    .map(Path::getFileName)
                    .map(Path::toString)
                    .filter(name -> name.startsWith("week-"))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException e) {
            System.err.println("Error reading test_results directory: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Get all well-typed test files for a specific week
     */
    private static List<String> getWellTypedTests(String week) {
        return getTestFiles(week, WELL_TYPED_DIR);
    }

    /**
     * Get all ill-typed test files for a specific week
     */
    private static List<String> getIllTypedTests(String week) {
        return getTestFiles(week, ILL_TYPED_DIR);
    }

    /**
     * Get test files from a specific week and type directory
     */
    private static List<String> getTestFiles(String week, String typeDir) {
        try {
            Path weekPath = Paths.get(TEST_RESULTS_DIR, week, typeDir);
            if (!Files.exists(weekPath)) {
                return Collections.emptyList();
            }
            
            return Files.list(weekPath)
                    .filter(Files::isRegularFile)
                    .map(Path::toString)
                    .filter(path -> path.endsWith(".stella"))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException e) {
            System.err.println("Error reading " + week + "/" + typeDir + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Test well-typed programs for a specific week
     */
    @ParameterizedTest(name = "{index} Well-typed test: {0}")
    @MethodSource("wellTypedTestProvider")
    void testWellTyped(String filepath) throws Exception {
        System.out.println("Testing well-typed: " + filepath);
        
        // Check if binary considers this well-typed
        String binaryOutput = getBinaryOutput(filepath);
        
        String[] args = new String[0];
        final InputStream original = System.in;
        final FileInputStream fips = new FileInputStream(filepath);
        System.setIn(fips);
        
        try {
            assertDoesNotThrow(() -> Main.main(args), 
                "Expected well-typed program to pass type checking: " + filepath + 
                " (Binary output: " + binaryOutput + ")");
            System.out.println("✅ Your Implementation: PASSED");
        } catch (AssertionError e) {
            // If exception was thrown, show what the binary expected
            System.out.println("❌ DISCREPANCY: Your implementation failed, but binary expected success:");
            System.out.println("🔍 Binary Output: " + binaryOutput);
            // Create a new assertion error with the binary output info
            String filename = new java.io.File(filepath).getName();
            throw new AssertionError("Expected well-typed program to pass type checking: " + filename + 
                " (Binary expected success: " + binaryOutput + ")", e);
        } finally {
            System.setIn(original);
        }
    }

    /**
     * Test ill-typed programs for a specific week
     */
    @ParameterizedTest(name = "{index} Ill-typed test: {0}")
    @MethodSource("illTypedTestProvider")
    void testIllTyped(String filepath) throws Exception {
        System.out.println("Testing ill-typed: " + filepath);
        
        // Get expected error from binary
        String binaryError = getBinaryError(filepath);
        
        String[] args = {filepath};  // Pass file path directly instead of using System.setIn
        // final FileInputStream fips = new FileInputStream(filepath);
        // final InputStream original = System.in;
        // System.setIn(fips);

        try {
            // Change Exception class to your specific
            System.out.println("DEBUG: About to call Main.main for " + filepath);
            Exception exception = assertThrows(Exception.class, 
                () -> Main.main(args), 
                "Expected ill-typed program to fail type checking: " + filepath + 
                " (Binary expected: " + binaryError + ")");
            System.out.println("✅ Your Implementation Error: " + exception.getMessage());
        } catch (AssertionError e) {
            // If no exception was thrown, show what the binary expected
            System.out.println("❌ DISCREPANCY: Your implementation passed, but binary expected error:");
            System.out.println("🔍 Binary Expected Error: " + binaryError);
            // Create a new assertion error with the binary error info
            String filename = new java.io.File(filepath).getName();
            throw new AssertionError("Expected java.lang.Exception (" + filename + " - " + binaryError + ") to be thrown, but nothing was thrown.", e);
        } finally {
            // System.setIn(original);
        }
    }

    /**
     * Provider for well-typed test files
     */
    static Stream<String> wellTypedTestProvider() {
        String week = getWeekParameter();
        List<String> tests = new ArrayList<>();
        
        if ("all".equals(week)) {
            // Get tests from all weeks
            List<String> weeks = getAvailableWeeks();
            for (String w : weeks) {
                tests.addAll(getWellTypedTests(w));
            }
        } else {
            // Get tests from specific week
            tests.addAll(getWellTypedTests(week));
        }
        
        if (tests.isEmpty()) {
            System.out.println("No well-typed tests found for week: " + week);
        }
        
        return tests.stream();
    }

    /**
     * Provider for ill-typed test files
     */
    static Stream<String> illTypedTestProvider() {
        String week = getWeekParameter();
        List<String> tests = new ArrayList<>();
        
        if ("all".equals(week)) {
            // Get tests from all weeks
            List<String> weeks = getAvailableWeeks();
            for (String w : weeks) {
                tests.addAll(getIllTypedTests(w));
            }
        } else {
            // Get tests from specific week
            tests.addAll(getIllTypedTests(week));
        }
        
        if (tests.isEmpty()) {
            System.out.println("No ill-typed tests found for week: " + week);
        }
        
        return tests.stream();
    }

    /**
     * Display test summary before running tests
     */
    @BeforeAll
    static void displayTestSummary() {
        String week = getWeekParameter();
        System.out.println("\n" + "=".repeat(60));
        System.out.println("STELLA WEEK TEST RUNNER");
        System.out.println("=".repeat(60));
        
        if ("all".equals(week)) {
            System.out.println("Running tests for ALL weeks");
            List<String> weeks = getAvailableWeeks();
            System.out.println("Available weeks: " + weeks);
            
            int totalWellTyped = 0;
            int totalIllTyped = 0;
            
            for (String w : weeks) {
                int wellTyped = getWellTypedTests(w).size();
                int illTyped = getIllTypedTests(w).size();
                totalWellTyped += wellTyped;
                totalIllTyped += illTyped;
                System.out.println(w + ": " + wellTyped + " well-typed, " + illTyped + " ill-typed");
            }
            
            System.out.println("TOTAL: " + totalWellTyped + " well-typed, " + totalIllTyped + " ill-typed");
        } else {
            System.out.println("Running tests for week: " + week);
            int wellTyped = getWellTypedTests(week).size();
            int illTyped = getIllTypedTests(week).size();
            System.out.println(week + ": " + wellTyped + " well-typed, " + illTyped + " ill-typed");
        }
        
        System.out.println("=".repeat(60) + "\n");
    }

    /**
     * Display test results summary after running tests
     */
    @AfterAll
    static void displayTestResults() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("TEST EXECUTION COMPLETED");
        System.out.println("=".repeat(60));
        System.out.println("Check the test output above for detailed results.");
        System.out.println("=".repeat(60) + "\n");
    }
    
    /**
     * Run the Stella binary on a file and capture its output
     */
    private static String getBinaryOutput(String filepath) {
        try {
            ProcessBuilder pb = new ProcessBuilder("../g.rybolovlev/stella", "typecheck");
            pb.redirectInput(ProcessBuilder.Redirect.from(new java.io.File(filepath)));
            
            Process process = pb.start();
            
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }
            
            StringBuilder error = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    error.append(line).append("\n");
                }
            }
            
            int exitCode = process.waitFor();
            
            // Return error output if there was an error, otherwise return normal output
            if (exitCode != 0 || error.length() > 0) {
                return error.toString().trim();
            } else {
                return output.toString().trim();
            }
            
        } catch (Exception e) {
            return "Error running binary: " + e.getMessage();
        }
    }
    
    /**
     * Get the error message from the binary for ill-typed programs
     */
    private static String getBinaryError(String filepath) {
        return getBinaryOutput(filepath);
    }
}
