package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustLoops extends RustLiSATestExecutor {

	@Test
	public void testForLoops() {
		TestConfiguration conf = TestHelpers.analysis("analysis/for-loops", "for-loops.rs");
		perform(conf);
	}

	@Test
	public void testBreakContinue() {
		TestConfiguration conf = TestHelpers.analysis("analysis/break-continue", "break-continue.rs");
		perform(conf);
	}

	@Test
	public void testRangeLoops() {
		TestConfiguration conf = TestHelpers.analysis("analysis/range-loops", "range-loops.rs");
		perform(conf);
	}

	@Test
	public void testInclusiveRanges() {
		TestConfiguration conf = TestHelpers.analysis("analysis/inclusive-ranges", "inclusive-ranges.rs");
		perform(conf);
	}

	@Test
	public void testRangeFromLoops() {
		TestConfiguration conf = TestHelpers.analysis("analysis/range-from-loops", "range-from-loops.rs");
		perform(conf);
	}

	@Test
	public void testCharRanges() {
		TestConfiguration conf = TestHelpers.analysis("analysis/char-ranges", "char-ranges.rs");
		perform(conf);
	}

	@Test
	public void testRangeAdapters() {
		TestConfiguration conf = TestHelpers.analysis("analysis/range-adapters", "range-adapters.rs");
		perform(conf);
	}
}
