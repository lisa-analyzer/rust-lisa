package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustReferences extends RustLiSATestExecutor {

	@Test
	public void testReferencesLoop() {
		TestConfiguration conf = TestHelpers.analysis("analysis/references-loop", "references-loop.rs");
		perform(conf);
	}

	@Test
	public void testReferencesStruct() {
		TestConfiguration conf = TestHelpers.analysis("analysis/references-struct", "references-struct.rs");
		perform(conf);
	}

	@Test
	public void testReferencesField() {
		TestConfiguration conf = TestHelpers.analysis("analysis/references-field", "references-field.rs");
		perform(conf);
	}

	@Test
	public void testReferencesTemporaries() {
		TestConfiguration conf = TestHelpers.analysis("analysis/references-temporaries",
				"references-temporaries.rs");
		perform(conf);
	}

	@Test
	public void testReferencesOperators() {
		TestConfiguration conf = TestHelpers.analysis("analysis/references-operators",
				"references-operators.rs");
		perform(conf);
	}

	@Test
	public void testRawPointers() {
		TestConfiguration conf = TestHelpers.analysis("analysis/raw-pointers", "raw-pointers.rs");
		perform(conf);
	}
}
