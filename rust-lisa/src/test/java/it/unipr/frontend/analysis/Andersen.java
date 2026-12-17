package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class Andersen extends RustLiSATestExecutor {

	@Test
	public void testAndersen1() {
		TestConfiguration conf = TestHelpers.analysis("analysis/andersen1", "andersen1.rs");
		perform(conf);
	}

	@Test
	public void testAndersen2() {
		TestConfiguration conf = TestHelpers.analysis("analysis/andersen2", "andersen2.rs");
		perform(conf);
	}

	@Test
	public void testAndersen3() {
		TestConfiguration conf = TestHelpers.analysis("analysis/andersen3", "andersen3.rs");
		perform(conf);
	}

	@Test
	public void testAndersen4() {
		TestConfiguration conf = TestHelpers.analysis("analysis/andersen4", "andersen4.rs");
		perform(conf);
	}
}
