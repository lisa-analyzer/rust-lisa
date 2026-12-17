package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGIfLet extends RustLiSATestExecutor {

	@Test
	public void testSimpleIfLet() {
		TestConfiguration conf = TestHelpers.cfg("cfg/simple-if-let", "simple-if-let.rs");
		perform(conf);
	}

}
