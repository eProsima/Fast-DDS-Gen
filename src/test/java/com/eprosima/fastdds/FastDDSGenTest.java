package test.com.eprosima.fastdds;

import org.junit.jupiter.api.Test;

import com.eprosima.integration.Command;

import com.eprosima.integration.TestManager;
import com.eprosima.integration.TestManager.TestLevel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.nio.file.Paths;
import java.nio.file.Files;

public class FastDDSGenTest
{

    private static final String INPUT_PATH = "thirdparty/dds-types-test/IDL";
    private static final String OUTPUT_PATH = "build/test/integration/idls";
    private static final String KEY_HASH_IDL_INPUT_PATH = "test/key_hash";

    private static boolean isUnix()
    {
        String os = System.getProperty("os.name").toLowerCase();
        return os.contains("nix") || os.contains("nux") || os.contains("aix");
    }

    @Test
    public void Context_getRelativeDir_Test()
    {
        String absolute_idl_dir = isUnix() ?
            "/home/testing/Prueba.idl" : "C:/Users/testing/Prueba.idl";
        String absolute_dir = isUnix() ?
            "/home/testing/" : "C:/Users/testing/";
        String absolute_root_dir = isUnix() ?
            "/home/" : "C:/Users/";

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    "Prueba.idl", new ArrayList<String>());

            assertEquals("", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    "dir/Prueba.idl", new ArrayList<String>());

            assertEquals("dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    "../../dir/Prueba.idl", new ArrayList<String>());

            assertEquals("../../dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    System.getProperty("user.dir") + "Prueba.idl", new ArrayList<String>());

            assertEquals("", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    System.getProperty("user.dir") + "dir/Prueba.idl", new ArrayList<String>());

            assertEquals("dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    System.getProperty("user.dir") + "../../dir/Prueba.idl", new ArrayList<String>());

            assertEquals("../../dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    absolute_idl_dir, new ArrayList<String>());

            assertEquals("", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    absolute_idl_dir, new ArrayList<String>());

            assertEquals("", ctx.getRelativeDir(absolute_dir));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    absolute_idl_dir, new ArrayList<String>());

            assertEquals("testing/", ctx.getRelativeDir(absolute_root_dir));
        }
    }

    @Test
    public void runTests()
    {
        if (!isUnix())
        {
            System.out.println("WARNING: The tests are only available with an unix system");
            return;
        }

        String list_tests_str = System.getProperty("list_tests");
        java.util.List<String> list_tests = null;

        if (null != list_tests_str)
        {
            list_tests = java.util.Arrays.asList(list_tests_str.split(",", -1));
        }

        String blacklist_tests_str = System.getProperty("blacklist_tests");
        java.util.List<String> blacklist_tests = null;

        if (null != blacklist_tests_str)
        {
            blacklist_tests = java.util.Arrays.asList(blacklist_tests_str.split(",", -1));
        }

        String cdr_version = System.getProperty("cdr_version");
        if (null == cdr_version)
        {
            cdr_version = "v2";
        }


        //Configure idl tests
        TestManager tests = new TestManager(
                TestLevel.RUN,
                "share/fastddsgen/java/fastddsgen",
                INPUT_PATH,
                OUTPUT_PATH,
                "CMake",
                cdr_version,
                list_tests,
                blacklist_tests);
        tests.addCMakeArguments("-DCMAKE_BUILD_TYPE=Debug");
        // Remove tests that are not supported
        tests.removeTests("basic_inner_types");

        // Keyed types whose serialized key changes length or alignment padding between values
        TestManager key_hash_tests = new TestManager(
                TestLevel.RUN,
                "share/fastddsgen/java/fastddsgen",
                KEY_HASH_IDL_INPUT_PATH,
                OUTPUT_PATH + "/key_hash",
                "CMake",
                cdr_version,
                list_tests,
                blacklist_tests);
        key_hash_tests.addCMakeArguments("-DCMAKE_BUILD_TYPE=Debug");

        boolean idlTestResult = tests.runTests();
        boolean keyHashTestResult = key_hash_tests.runTests();
        boolean testResult = idlTestResult && keyHashTestResult;
        assertEquals(true, testResult);
    }
}
