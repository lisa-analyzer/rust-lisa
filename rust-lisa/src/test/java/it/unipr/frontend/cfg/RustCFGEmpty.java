package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGEmpty extends RustLiSATestExecutor {

	@Test
	public void testEmptyFunctions() {
		TestConfiguration conf = TestHelpers.cfg("cfg/empty-function", "empty-function.rs");
		perform(conf);
	}

	@Test
	public void testEmptyStatement() {
		TestConfiguration conf = TestHelpers.cfg("cfg/empty-statement", "empty-statement.rs");
		perform(conf);
	}

	@Test
	public void testEmptyMethod() {
		TestConfiguration conf = TestHelpers.cfg("cfg/empty-method", "empty-method.rs");
		perform(conf);
	}
}
