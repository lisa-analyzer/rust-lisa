package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustArray extends RustLiSATestExecutor {

	@Test
	public void testArray() {
		TestConfiguration conf = TestHelpers.analysis("analysis/array", "array.rs");
		perform(conf);
	}

	@Test
	public void testArrayCopies() {
		TestConfiguration conf = TestHelpers.analysis("analysis/array-copies", "array-copies.rs");
		perform(conf);
	}

	@Test
	public void testArrayLoops() {
		TestConfiguration conf = TestHelpers.analysis("analysis/array-loops", "array-loops.rs");
		perform(conf);
	}

	@Test
	public void testEmptyArrays() {
		TestConfiguration conf = TestHelpers.analysis("analysis/empty-arrays", "empty-arrays.rs");
		perform(conf);
	}
}
