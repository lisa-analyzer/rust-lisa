package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustLogical extends RustLiSATestExecutor {

	@Test
	public void testLogical() {
		TestConfiguration conf = TestHelpers.analysis("analysis/logical", "logical.rs");
		perform(conf);
	}

}
