package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("References to local variables (&x) need a memory cell for each local variable, which LiSA 1.0 does not provide: "
		+ "the expected results come from the LiSA 0.1b8 snapshot the andersen branch was built on")
public class Andersen extends RustLiSATestExecutor {

	@Test
	public void testAndersen1() {
		TestConfiguration conf = TestHelpers.pointBased("analysis/andersen1", "andersen1.rs");
		perform(conf);
	}

	@Test
	public void testAndersen2() {
		TestConfiguration conf = TestHelpers.pointBased("analysis/andersen2", "andersen2.rs");
		perform(conf);
	}

	@Test
	public void testAndersen3() {
		TestConfiguration conf = TestHelpers.pointBased("analysis/andersen3", "andersen3.rs");
		perform(conf);
	}

	@Test
	public void testAndersen4() {
		TestConfiguration conf = TestHelpers.pointBased("analysis/andersen4", "andersen4.rs");
		perform(conf);
	}
}
