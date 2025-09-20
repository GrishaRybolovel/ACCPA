import java.io.FileInputStream;
import java.io.InputStream;

public class debug_test {
    public static void main(String[] args) throws Exception {
        System.out.println("Testing ERROR_MISSING_MAIN detection...");
        
        String filepath = "test_results/week-2/ill-typed/90.stella";
        final FileInputStream fips = new FileInputStream(filepath);
        final InputStream original = System.in;
        System.setIn(fips);
        
        try {
            System.out.println("About to call Main.main...");
            org.stella.Main.main(new String[0]);
            System.out.println("Main.main completed without exception!");
        } catch (Exception e) {
            System.out.println("Exception caught: " + e.getMessage());
        } finally {
            System.setIn(original);
        }
    }
}
