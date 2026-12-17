package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGIf extends RustLiSATestExecutor {

	@Test
	public void testSimpleIf() {
		TestConfiguration conf = TestHelpers.cfg("cfg/simple-if", "simple-if.rs");
		perform(conf);
	}

	@Test
	public void testIfElse() {
		TestConfiguration conf = TestHelpers.cfg("cfg/if-else", "if-else.rs");
		perform(conf);
	}

	@Test
	public void testIfElseif() {
		TestConfiguration conf = TestHelpers.cfg("cfg/if-elseif", "if-elseif.rs");
		perform(conf);
	}

	@Test
	public void testIfElseifElse() {
		TestConfiguration conf = TestHelpers.cfg("cfg/if-elseif-else", "if-elseif-else.rs");
		perform(conf);
	}

	@Test
	public void testMultipleIf() {
		TestConfiguration conf = TestHelpers.cfg("cfg/multiple-if", "multiple-if.rs");
		perform(conf);
	}

	@Test
	public void testMoreThanOneIf() {
		TestConfiguration conf = TestHelpers.cfg("cfg/more-than-one-if", "more-than-one-if.rs");
		perform(conf);
	}

}
