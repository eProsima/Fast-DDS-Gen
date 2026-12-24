package test.com.eprosima.fastdds;

import org.junit.jupiter.api.Test;

import com.eprosima.fastdds.idl.grammar.Context;
import com.eprosima.idl.generator.manager.TemplateManager;
import com.eprosima.idl.parser.tree.TypeDeclaration;

import com.eprosima.integration.Command;

import com.eprosima.integration.Test.FailIfErrLevel;
import com.eprosima.integration.TestManager;
import com.eprosima.integration.TestManager.TestLevel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
                    new TemplateManager(), "Prueba.idl", new ArrayList<String>(), false);

            assertEquals("", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), "dir/Prueba.idl", new ArrayList<String>(), false);

            assertEquals("dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), "../../dir/Prueba.idl", new ArrayList<String>(), false);

            assertEquals("../../dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), System.getProperty("user.dir") + "Prueba.idl", new ArrayList<String>(), false);

            assertEquals("", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), System.getProperty("user.dir") + "dir/Prueba.idl", new ArrayList<String>(), false);

            assertEquals("dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), System.getProperty("user.dir") + "../../dir/Prueba.idl", new ArrayList<String>(), false);

            assertEquals("../../dir/", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), absolute_idl_dir, new ArrayList<String>(), false);

            assertEquals("", ctx.getRelativeDir(null));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), absolute_idl_dir, new ArrayList<String>(), false);

            assertEquals("", ctx.getRelativeDir(absolute_dir));
        }

        {
            com.eprosima.idl.context.Context ctx = new com.eprosima.idl.context.Context(
                    new TemplateManager(), absolute_idl_dir, new ArrayList<String>(), false);

            assertEquals("testing/", ctx.getRelativeDir(absolute_root_dir));
        }
    }


    @Test
    public void Context_getHeaderGuardName_UsesFilePath_Test()
    {
        Context first_ctx = new Context(
                new TemplateManager(),
                "idl\\package_one\\common\\status_list.idl",
                new ArrayList<String>(),
                false,
                false,
                null,
                false,
                false,
                false,
                false);
        Context second_ctx = new Context(
                new TemplateManager(),
                "idl/package_two/common/status_list.idl",
                new ArrayList<String>(),
                false,
                false,
                null,
                false,
                false,
                false,
                false);
        Context third_ctx = new Context(
                new TemplateManager(),
                "idl/package_two/common/status/list.idl",
                new ArrayList<String>(),
                false,
                false,
                null,
                false,
                false,
                false,
                false);

        assertEquals(
                "IDL__PACKAGE_ONE__COMMON__STATUS_LIST_IDL",
                first_ctx.getHeaderGuardName());
        assertEquals(
                "IDL__PACKAGE_TWO__COMMON__STATUS_LIST_IDL",
                second_ctx.getHeaderGuardName());
        assertEquals(
                "IDL__PACKAGE_TWO__COMMON__STATUS__LIST_IDL",
                third_ctx.getHeaderGuardName());
    }

    @Test
    public void Context_getHeaderGuardName_DependsOnDeclarations_Test()
    {
        Context ctx = new Context(
                new TemplateManager(),
                "dir-one/impl-type.idl",
                new ArrayList<String>(),
                false,
                false,
                null,
                false,
                false,
                false,
                false);
        TypeDeclaration typedecl = new TypeDeclaration(
                ctx.getScopeFile(),
                true,
                "module::scope",
                "ScopedType",
                ctx.createAliasTypeCode("module::scope", "ScopedType"),
                null);

        ctx.addTypeDeclaration(typedecl);

        assertEquals("DIR_ONE__IMPL_TYPE_IDL_MODULE_SCOPE", ctx.getHeaderGuardName());
    }

    @Test
    public void KeyHash_maxKeySizeAndUnboundedKeys_Test() throws Exception
    {
        // The maximum key size decides between the raw serialized key and its MD5 as key hash (DDS-XTypes 1.3, 7.6.8),
        // so it must count only what serialize_key() writes. A key with an unbounded sequence or map has no maximum
        // size and always uses MD5.
        String output_dir = OUTPUT_PATH + "/key_hash_sizes";
        Files.createDirectories(Paths.get(output_dir));

        assertTrue(com.eprosima.fastdds.fastddsgen.loadPlatforms());
        com.eprosima.fastdds.fastddsgen generator = new com.eprosima.fastdds.fastddsgen(new String[] {
                "-replace", "-flat-output-dir", "-d", output_dir, KEY_HASH_IDL_INPUT_PATH + "/key_hash.idl"});
        assertTrue(generator.execute());

        String cdr_aux = new String(Files.readAllBytes(Paths.get(output_dir, "key_hashCdrAux.hpp")));
        String[][] expected_sizes = {
            // Key { i.i_a.a, i.c }: neither the non-key members nor the DHEADERs of the nested types are counted.
            {"KeyedNestedNoKeyStruct", "8"},
            {"KeyedNestedNoKeyStructFinal", "8"},
            {"KeyedNestedNoKeyStructArray", "8"},
            // Through an alias, a nested structure only contributes its key too (12 bytes if it were serialized whole).
            {"KeyedNestedNoKeyAliasStruct", "8"},
            // Key members only: a string<16> and a short, then a long long aligned to 4 bytes.
            {"KeyedNestedStruct", "32"},
            {"KeyedNestedAliasStruct", "32"},
            {"KeyedNestedAliasAliasStruct", "32"},
            // A derived structure: the key of its base type, or all the members of the hierarchy if it has no key,
            // in MemberId order (16 bytes for the long long after the long).
            {"KeyedNestedKeyedDerivedStruct", "32"},
            {"KeyedNestedNoKeyDerivedStruct", "8"},
            {"KeyedNestedNoKeyAliasDerivedStruct", "8"},
            {"KeyedNestedIdOrderStruct", "12"},
            // An unbounded string counts as 255 characters, also in a nested structure.
            {"KeyedNestedStringStruct", "264"},
            {"KeyedNestedExternalStruct", "8"},
            // Maps in a structure without key members are not part of the key (28 bytes with them).
            {"KeyedNestedNoKeyMapStruct", "4"},
            // A @non_serialized member is not part of the key.
            {"KeyedNestedNoKeyNonSerializedStruct", "4"},
            {"KeyedShortBoundedString", "13"},
            {"KeyedShortBoundedStringAndULong", "16"},
            // An unbounded sequence counts as empty.
            {"KeyedUnboundedSequence", "4"}};
        for (String[] check : expected_sizes)
        {
            String constant = "constexpr uint32_t key_hash_" + check[0] + "_max_key_cdr_typesize {" + check[1] +
                    "UL};";
            assertTrue(cdr_aux.contains(constant), "Missing '" + constant + "' in:\n" + cdr_aux);
        }

        // serialize_key() writes only the key of a structure reached through aliases.
        String cdr_aux_impl = new String(Files.readAllBytes(Paths.get(output_dir, "key_hashCdrAux.ipp")));
        for (String type : new String[] {"KeyedNestedAliasStruct", "KeyedNestedAliasAliasStruct"})
        {
            String body = serializeKeyBody(cdr_aux_impl, type);
            assertTrue(body.contains("serialize_key(scdr, data.key_inner());"), type + ":\n" + body);
        }
        // The members of a hierarchy are written in MemberId order, inherited ones included.
        String derived = serializeKeyBody(cdr_aux_impl, "KeyHashNoKeyDerived");
        assertTrue(derived.indexOf("scdr << data.a();") >= 0 &&
                derived.indexOf("scdr << data.b();") > derived.indexOf("scdr << data.a();"), derived);
        String id_order = serializeKeyBody(cdr_aux_impl, "KeyHashIdOrderDerived");
        assertTrue(id_order.indexOf("scdr << data.b();") >= 0 &&
                id_order.indexOf("scdr << data.a();") > id_order.indexOf("scdr << data.b();"), id_order);
        String alias_derived = serializeKeyBody(cdr_aux_impl, "KeyHashNoKeyAliasDerived");
        assertTrue(alias_derived.indexOf("scdr << data.a();") >= 0 &&
                alias_derived.indexOf("scdr << data.b();") > alias_derived.indexOf("scdr << data.a();"),
                alias_derived);
        String keyed_derived = serializeKeyBody(cdr_aux_impl, "KeyHashKeyedDerived");
        assertTrue(keyed_derived.contains("scdr << data.key_string();") &&
                keyed_derived.contains("scdr << data.key_short();") && !keyed_derived.contains("var_long") &&
                !keyed_derived.contains("derived_long"), keyed_derived);
        // A null external structure throws, as Fast CDR does for other external members.
        String external = serializeKeyBody(cdr_aux_impl, "KeyHashNestedExternal");
        assertTrue(external.contains("if (!data.e())") && external.contains("serialize_key(scdr, *data.e());"),
                external);
        String with_maps = serializeKeyBody(cdr_aux_impl, "KeyHashNestedWithMaps");
        assertTrue(with_maps.contains("scdr << data.a();") && !with_maps.contains("_map()"), with_maps);
        String non_serialized = serializeKeyBody(cdr_aux_impl, "KeyHashNestedNonSerialized");
        assertTrue(non_serialized.contains("scdr << data.a();") && !non_serialized.contains("not_serialized"),
                non_serialized);

        String pub_sub_types = new String(Files.readAllBytes(Paths.get(output_dir, "key_hashPubSubTypes.cxx")));
        String[][] expected_unbounded = {
            {"KeyedUnboundedSequence", "true"},
            {"KeyedUnboundedStringSequence", "true"},
            {"KeyedUnboundedStringAppendable", "false"},
            {"KeyedNestedNoKeyStruct", "false"},
            // The unbounded map is not part of the key.
            {"KeyedNestedNoKeyMapStruct", "false"},
            {"KeyedShortBoundedString", "false"}};
        for (String[] check : expected_unbounded)
        {
            // The flag is only in the second compute_key(), the one that serializes the key.
            String function = " " + check[0] + "PubSubType::compute_key(";
            int begin = pub_sub_types.indexOf(function);
            assertTrue(begin >= 0, "Missing '" + function + "'");
            begin = pub_sub_types.indexOf(function, begin + 1);
            assertTrue(begin >= 0, "Missing second '" + function + "'");
            int flag = pub_sub_types.indexOf("constexpr bool key_is_unbounded {", begin);
            assertTrue(flag >= 0, "Missing key_is_unbounded after '" + function + "'");
            int end = pub_sub_types.indexOf("}", flag);
            assertEquals("constexpr bool key_is_unbounded {" + check[1], pub_sub_types.substring(flag, end),
                    check[0]);
        }
    }

    private static String serializeKeyBody(
            String cdr_aux_impl,
            String type)
    {
        String function = "void serialize_key(\n        eprosima::fastcdr::Cdr& scdr,\n        const key_hash::" + type +
                "& data)\n{";
        int begin = cdr_aux_impl.indexOf(function);
        assertTrue(begin >= 0, "Missing serialize_key() of " + type);
        return cdr_aux_impl.substring(begin, cdr_aux_impl.indexOf("\n}", begin));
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

        //Configure idl tests
        TestManager tests = new TestManager(
                TestLevel.RUN,
                "share/fastddsgen/java/fastddsgen",
                INPUT_PATH,
                OUTPUT_PATH + "/cmake",
                "-example CMake",
                list_tests,
                blacklist_tests);
        tests.addCMakeArguments("-DCMAKE_BUILD_TYPE=Debug");
        tests.removeTests("basic_inner_types");

        java.util.List<String> python_blacklist_tests = new java.util.ArrayList<>();
        if (blacklist_tests != null)
        {
            python_blacklist_tests.addAll(blacklist_tests);
        }
        python_blacklist_tests.add("constants"); // swig not support constants with the same name in different modules
        python_blacklist_tests.add("declarations"); // swig not support structures with the same name in different modules
        python_blacklist_tests.add("enumerations"); // swig not support enumerations with the same name in different modules
        python_blacklist_tests.add("exceptions"); // swig not support structures with the same name in different modules
        python_blacklist_tests.add("external");
        python_blacklist_tests.add("inner_const_and_typedef"); // swig not support constants with the same name in different modules
        python_blacklist_tests.add("interfaces"); // swig not support structures with the same name in different modules
        python_blacklist_tests.add("modules"); // swig not support structures with the same name in different modules

        TestManager python_tests = new TestManager(
                TestLevel.COMPILE,
                "share/fastddsgen/java/fastddsgen",
                INPUT_PATH,
                OUTPUT_PATH + "/python",
                "-python",
                list_tests,
                python_blacklist_tests);
        python_tests.addCMakeArguments("-DCMAKE_BUILD_TYPE=Debug");
        python_tests.removeTests("basic_inner_types");

        // Keyed types whose serialized key changes length or alignment padding between values
        TestManager key_hash_tests = new TestManager(
                TestLevel.RUN,
                "share/fastddsgen/java/fastddsgen",
                KEY_HASH_IDL_INPUT_PATH,
                OUTPUT_PATH + "/key_hash/cmake",
                "-example CMake",
                list_tests,
                blacklist_tests);
        key_hash_tests.addCMakeArguments("-DCMAKE_BUILD_TYPE=Debug");

        boolean cmakeTestResult = tests.runTests(FailIfErrLevel.COMPILE);
        boolean pythonTestResult = python_tests.runTests(FailIfErrLevel.CONFIGURE);
        boolean keyHashTestResult = key_hash_tests.runTests(FailIfErrLevel.COMPILE);
        boolean testResult = cmakeTestResult && pythonTestResult && keyHashTestResult;
        assertEquals(true, testResult);
    }
}
