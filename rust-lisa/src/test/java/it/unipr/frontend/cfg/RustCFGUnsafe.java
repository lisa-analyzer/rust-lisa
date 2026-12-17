package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGUnsafe extends RustLiSATestExecutor {

	@Test
	public void testUnsafeBlock() {
		TestConfiguration conf = TestHelpers.cfg("cfg/unsafe-block", "unsafe-block.rs");
		perform(conf);
	}

	@Test
	public void testUnsafeFn() {
		TestConfiguration conf = TestHelpers.cfg("cfg/unsafe-fn", "unsafe-fn.rs");
		perform(conf);
	}

	@Test
	public void testUnsafeMethod() {
		TestConfiguration conf = TestHelpers.cfg("cfg/unsafe-method", "unsafe-method.rs");
		perform(conf);
	}

}
