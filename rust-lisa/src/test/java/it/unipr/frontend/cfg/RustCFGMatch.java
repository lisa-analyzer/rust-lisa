package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGMatch extends RustLiSATestExecutor {

	@Test
	public void testExprMatch() {
		TestConfiguration conf = TestHelpers.cfg("cfg/expr-match", "expr-match.rs");
		perform(conf);
	}

	@Test
	public void testBlockyMatch() {
		TestConfiguration conf = TestHelpers.cfg("cfg/blocky-match", "blocky-match.rs");
		perform(conf);
	}

	@Test
	public void testMixAndMatch() {
		TestConfiguration conf = TestHelpers.cfg("cfg/mix-and-match", "mix-and-match.rs");
		perform(conf);
	}

	@Test
	public void testMatchIf() {
		TestConfiguration conf = TestHelpers.cfg("cfg/match-if", "match-if.rs");
		perform(conf);
	}

	@Test
	public void testMatchOr() {
		TestConfiguration conf = TestHelpers.cfg("cfg/match-or", "match-or.rs");
		perform(conf);
	}

	@Test
	public void testMatchCatchAll() {
		TestConfiguration conf = TestHelpers.cfg("cfg/match-catch-all", "match-catch-all.rs");
		perform(conf);
	}

}
