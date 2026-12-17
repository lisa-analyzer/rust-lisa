package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustLet extends RustLiSATestExecutor {

	@Test
	public void testLet() {
		TestConfiguration conf = TestHelpers.analysis("analysis/let", "let.rs");
		perform(conf);
	}
}
