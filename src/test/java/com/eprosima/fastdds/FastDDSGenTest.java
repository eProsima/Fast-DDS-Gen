package test.com.eprosima.fastdds;

import org.junit.jupiter.api.Test;

import com.eprosima.integration.Command;
import com.eprosima.integration.IDL;
import com.eprosima.integration.TestManager;
import com.eprosima.integration.TestManager.TestLevel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.nio.file.Paths;
import java.nio.file.Files;

public class FastDDSGenTest
{
    private static final String INPUT_PATH = "thirdparty/idl-parser/test/idls";
    private static final String OUTPUT_PATH = "build/test/integration";
    private static final String KEY_HASH_IDL_INPUT_PATH = "test/key_hash";

    private static boolean isUnix()
    {
        String os = System.getProperty("os.name").toLowerCase();
        return os.contains("nix") || os.contains("nux") || os.contains("aix");
    }

    @Test
    public void runTests()
    {
        if (!isUnix())
        {
            System.out.println("WARNING: The tests are only available with an unix system");
            return;
        }

        //Configure idl tests
        TestManager tests = new TestManager(TestLevel.RUN, "share/fastddsgen/java/fastddsgen", INPUT_PATH,
                        OUTPUT_PATH + "/idls", "CMake");
        tests.removeTests(IDL.ARRAY_NESTED, IDL.SEQUENCE_NESTED);

        // Keyed type whose serialized key can be longer than its maximum size. TestManager only runs the IDL files named
        // in the IDL enum, so its file is string.idl.
        TestManager key_hash_tests = new TestManager(TestLevel.RUN, "share/fastddsgen/java/fastddsgen",
                        KEY_HASH_IDL_INPUT_PATH, OUTPUT_PATH + "/key_hash", "CMake");
        key_hash_tests.removeTests(TestManager.ALL_IDLS);
        key_hash_tests.addTests(IDL.STRING);

        boolean idlTestResult = tests.runTests();
        boolean keyHashTestResult = key_hash_tests.runTests();
        boolean testResult = idlTestResult && keyHashTestResult;
        assertEquals(true, testResult);
    }

}
