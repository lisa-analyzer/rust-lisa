package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGReturn extends RustLiSATestExecutor {

	@Test
	public void testReturnVoid() {
		TestConfiguration conf = TestHelpers.cfg("cfg/return-void", "return-void.rs");
		perform(conf);
	}

	@Test
	public void testReturn() {
		TestConfiguration conf = TestHelpers.cfg("cfg/return", "return.rs");
		perform(conf);
	}

	@Test
	public void testImplicitReturn() {
		TestConfiguration conf = TestHelpers.cfg("cfg/implicit-return", "implicit-return.rs");
		perform(conf);
	}

	@Test
	public void testUnreachable() {
		TestConfiguration conf = TestHelpers.cfg("cfg/unreachable", "unreachable.rs");
		perform(conf);
	}
}
