package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustStruct extends RustLiSATestExecutor {

	@Test
	public void testStruct() {
		TestConfiguration conf = TestHelpers.analysis("analysis/struct", "struct.rs");
		perform(conf);
	}

	@Test
	public void testFieldCopies() {
		TestConfiguration conf = TestHelpers.analysis("analysis/field-copies", "field-copies.rs");
		perform(conf);
	}
}
