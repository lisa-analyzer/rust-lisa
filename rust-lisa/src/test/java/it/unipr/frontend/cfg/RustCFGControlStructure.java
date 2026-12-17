package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGControlStructure extends RustLiSATestExecutor {

	@Test
	public void testLoop() {
		TestConfiguration conf = TestHelpers.cfg("cfg/loop", "loop.rs");
		perform(conf);
	}

	@Test
	public void testWhile() {
		TestConfiguration conf = TestHelpers.cfg("cfg/while", "while.rs");
		perform(conf);
	}

	@Test
	public void testFor() {
		TestConfiguration conf = TestHelpers.cfg("cfg/for", "for.rs");
		perform(conf);
	}

	@Test
	public void testNestedLoops() {
		TestConfiguration conf = TestHelpers.cfg("cfg/nested-loops", "nested-loops.rs");
		perform(conf);
	}

	@Test
	public void testEuclidianGCD() {
		TestConfiguration conf = TestHelpers.cfg("cfg/euclidian-gcd", "euclidian-gcd.rs");
		perform(conf);
	}
}
