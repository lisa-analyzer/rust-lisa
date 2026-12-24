package it.unipr.frontend.analysis;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustNumericalTest extends RustLiSATestExecutor {

	@Test
	public void testNumerical() {
		TestConfiguration conf = TestHelpers.analysis("analysis/numerical", "numerical.rs");
		perform(conf);
	}

	@Test
	public void testNegation() {
		TestConfiguration conf = TestHelpers.analysis("analysis/negation", "negation.rs");
		perform(conf);
	}

	@Test
	public void testOverloadedOperators() {
		TestConfiguration conf = TestHelpers.analysis("analysis/overloaded-operators", "overloaded-operators.rs");
		perform(conf);
	}

	@Test
	public void testIntegerDivision() {
		TestConfiguration conf = TestHelpers.analysis("analysis/integer-division", "integer-division.rs");
		perform(conf);
	}

	@Test
	public void testRemainders() {
		TestConfiguration conf = TestHelpers.analysis("analysis/remainders", "remainders.rs");
		perform(conf);
	}

	@Test
	public void testFloatDivision() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-division", "float-division.rs");
		perform(conf);
	}

	@Test
	public void testFloatComparisons() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-comparisons", "float-comparisons.rs");
		perform(conf);
	}

	@Test
	public void testFloatRounding() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-rounding", "float-rounding.rs");
		perform(conf);
	}

	@Test
	public void testFloatExact() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-exact", "float-exact.rs");
		perform(conf);
	}

	@Test
	public void testFloatInference() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-inference", "float-inference.rs");
		perform(conf);
	}

	@Test
	public void testFloatContexts() {
		TestConfiguration conf = TestHelpers.analysis("analysis/float-contexts", "float-contexts.rs");
		perform(conf);
	}

	@Test
	public void testIntegerInference() {
		TestConfiguration conf = TestHelpers.analysis("analysis/integer-inference", "integer-inference.rs");
		perform(conf);
	}

	@Test
	public void testRemainderRanges() {
		TestConfiguration conf = TestHelpers.analysis("analysis/remainder-ranges", "remainder-ranges.rs");
		perform(conf);
	}

}
