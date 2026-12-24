package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustMatch extends RustLiSATestExecutor {

	@Test
	public void testMatch() {
		TestConfiguration conf = TestHelpers.analysis("analysis/match", "match.rs");
		perform(conf);
	}

	@Test
	public void testDestructuring() {
		TestConfiguration conf = TestHelpers.analysis("analysis/destructuring", "destructuring.rs");
		perform(conf);
	}

	@Test
	public void testEnumPayloads() {
		TestConfiguration conf = TestHelpers.analysis("analysis/enum-payloads", "enum-payloads.rs");
		perform(conf);
	}

	@Test
	public void testOpenRangePatterns() {
		TestConfiguration conf = TestHelpers.analysis("analysis/open-range-patterns", "open-range-patterns.rs");
		perform(conf);
	}
}
