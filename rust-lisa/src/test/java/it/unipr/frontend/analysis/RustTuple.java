package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustTuple extends RustLiSATestExecutor {

	@Test
	public void testTuple() {
		TestConfiguration conf = TestHelpers.pointBased("analysis/tuple", "tuple.rs");
		perform(conf);
	}
}
