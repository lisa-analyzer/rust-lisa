package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCasts extends RustLiSATestExecutor {

	@Test
	public void testCasts() {
		TestConfiguration conf = TestHelpers.analysis("analysis/casts", "casts.rs");
		perform(conf);
	}

}
