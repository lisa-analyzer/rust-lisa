package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustBitwise extends RustLiSATestExecutor {

	@Test
	public void testBitwise() {
		TestConfiguration conf = TestHelpers.analysis("analysis/bitwise", "bitwise.rs");
		perform(conf);
	}

	@Test
	public void testShifts() {
		TestConfiguration conf = TestHelpers.analysis("analysis/shifts", "shifts.rs");
		perform(conf);
	}

	@Test
	public void testShiftIntervals() {
		TestConfiguration conf = TestHelpers.analysis("analysis/shift-intervals", "shift-intervals.rs");
		perform(conf);
	}

	@Test
	public void testBitwiseIntervals() {
		TestConfiguration conf = TestHelpers.analysis("analysis/bitwise-intervals", "bitwise-intervals.rs");
		perform(conf);
	}
}
