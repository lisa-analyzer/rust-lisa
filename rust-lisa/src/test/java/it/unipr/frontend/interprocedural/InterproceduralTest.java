package it.unipr.frontend.interprocedural;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.DefaultConfiguration;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

public class InterproceduralTest extends RustLiSATestExecutor {

	@Test
	public void testSum() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/sum", "sum.rs");
		perform(conf);
	}

	@Test
	public void testRectangle() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/rectangle", "rectangle.rs");
		perform(conf);
	}

	@Test
	public void testGeometry() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/geometry", "geometry.rs");
		perform(conf);
	}

	@Test
	public void testBookMethods() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/book-methods", "book-methods.rs");
		perform(conf);
	}

	@Test
	public void testParameterPassage() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/parameter-passage",
				"parameter-passage.rs");
		perform(conf);
	}

	@Test
	public void testBookEnums() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/book-enums", "book-enums.rs");
		perform(conf);
	}

	@Test
	public void testPaper1() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/paper1", "paper1.rs");
		perform(conf);
	}

	@Test
	public void testPaper2() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/paper2", "paper2.rs");
		perform(conf);
	}

	@Test
	public void testPaper3() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/paper3", "paper3.rs");
		conf.interproceduralAnalysis = DefaultConfiguration.defaultInterproceduralAnalysis();
		perform(conf);
	}

	@Test
	public void testMutReferenceParameter() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/mut-reference-parameter",
				"mut-reference-parameter.rs");
		perform(conf);
	}

	@Test
	public void testStructReferences() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/struct-references",
				"struct-references.rs");
		perform(conf);
	}

	@Test
	public void testFieldReferences() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/field-references",
				"field-references.rs");
		perform(conf);
	}

	@Test
	public void testJoinedCopies() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/joined-copies", "joined-copies.rs");
		perform(conf);
	}

	@Test
	public void testAssociatedFunctions() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/associated-functions",
				"associated-functions.rs");
		perform(conf);
	}

	@Test
	public void testSlices() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/slices", "slices.rs");
		perform(conf);
	}

	@Test
	public void testImplBlocks() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/impl-blocks", "impl-blocks.rs");
		perform(conf);
	}

	@Test
	public void testParameterReferences() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/parameter-references",
				"parameter-references.rs");
		perform(conf);
	}

	@Test
	public void testModules() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/modules", "modules.rs");
		perform(conf);
	}

	@Test
	public void testModuleFiles() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/module-files", "module-files.rs");
		perform(conf);
	}

	@Test
	public void testTryOperator() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/try-operator", "try-operator.rs");
		perform(conf);
	}

	@Test
	public void testTraitDefaultMethods() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/trait-default-methods",
				"trait-default-methods.rs");
		perform(conf);
	}

	@Test
	public void testMethodReceivers() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/method-receivers",
				"method-receivers.rs");
		perform(conf);
	}

	@Test
	public void testTupleParameters() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/tuple-parameters",
				"tuple-parameters.rs");
		perform(conf);
	}

	@Test
	public void testTailExpressions() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/tail-expressions",
				"tail-expressions.rs");
		perform(conf);
	}

	@Test
	public void testStructUpdate() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/struct-update", "struct-update.rs");
		perform(conf);
	}

	@Test
	public void testQualifiedCalls() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/qualified-calls",
				"qualified-calls.rs");
		perform(conf);
	}

	@Test
	public void testRootFunctions() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/root-functions", "root-functions.rs");
		perform(conf);
	}

	@Test
	public void testStatics() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/statics", "statics.rs");
		perform(conf);
	}

	@Test
	public void testEnums() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/enums", "enums.rs");
		perform(conf);
	}

	@Test
	public void testImportedVariants() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/imported-variants",
				"imported-variants.rs");
		perform(conf);
	}

	@Test
	public void testAssociatedConstants() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/associated-constants",
				"associated-constants.rs");
		perform(conf);
	}

	@Test
	public void testConstantsOrder() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/constants-order", "constants-order.rs");
		perform(conf);
	}

	@Test
	public void testNestedFunctions() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/nested-functions",
				"nested-functions.rs");
		perform(conf);
	}

	@Test
	public void testRecursion() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/recursion", "recursion.rs");
		perform(conf);
	}

	@Test
	public void testExternalPaths() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/external-paths", "external-paths.rs");
		perform(conf);
	}

	@Test
	public void testExternalTypes() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/external-types", "external-types.rs");
		perform(conf);
	}

	@Test
	public void testExternalNames() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/external-names", "external-names.rs");
		perform(conf);
	}

	@Test
	public void testUnknownReceivers() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/unknown-receivers",
				"unknown-receivers.rs");
		perform(conf);
	}

	@Test
	// the names of glob imports from outside the crate were looked up
	// exponentially many times
	@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
	public void testGlobImports() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/glob-imports", "glob-imports.rs");
		perform(conf);
	}

	@Test
	public void testFunctionValues() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/function-values",
				"function-values.rs");
		perform(conf);
	}

	@Test
	public void testImplTrait() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/impl-trait", "impl-trait.rs");
		perform(conf);
	}

	@Test
	public void testTraitObjects() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/trait-objects", "trait-objects.rs");
		perform(conf);
	}

	@Test
	public void testNestedImports() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/nested-imports", "nested-imports.rs");
		perform(conf);
	}

	@Test
	public void testAssociatedTypes() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/associated-types",
				"associated-types.rs");
		perform(conf);
	}

	@Test
	public void testLibraryModels() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/library-models", "library-models.rs");
		perform(conf);
	}

	@Test
	public void testLibraryReferences() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/library-references",
				"library-references.rs");
		perform(conf);
	}

	@Test
	public void testLibraryFloats() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/library-floats", "library-floats.rs");
		perform(conf);
	}

	@Test
	public void testLibraryConstants() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/library-constants",
				"library-constants.rs");
		perform(conf);
	}

	@Test
	public void testLibraryOrdMethods() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/library-ord-methods",
				"library-ord-methods.rs");
		perform(conf);
	}

	@Test
	public void testPrimitiveImpls() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/primitive-impls",
				"primitive-impls.rs");
		perform(conf);
	}

	@Test
	public void testEmptyArrayCalls() {
		TestConfiguration conf = TestHelpers.interprocedural("interprocedural/empty-array-calls",
				"empty-array-calls.rs");
		perform(conf);
	}
}
