package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustScopes extends RustLiSATestExecutor {

	@Test
	public void testScopes() {
		TestConfiguration conf = TestHelpers.analysis("analysis/scopes", "scopes.rs");
		perform(conf);
	}
}
