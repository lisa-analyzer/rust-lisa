package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustLiterals extends RustLiSATestExecutor {

	@Test
	public void testLiterals() {
		TestConfiguration conf = TestHelpers.analysis("analysis/literals", "literals.rs");
		perform(conf);
	}

	@Test
	public void testFloatLiterals() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-literals", "float-literals.rs");
		perform(conf);
	}

}
