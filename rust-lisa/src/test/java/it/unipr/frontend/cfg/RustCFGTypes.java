package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGTypes extends RustLiSATestExecutor {

	@Test
	public void testTypeParsing() {
		TestConfiguration conf = TestHelpers.cfg("cfg/type-parsing", "type-parsing.rs");
		perform(conf);
	}

	@Test
	public void testStructParsing() {
		TestConfiguration conf = TestHelpers.cfg("cfg/struct-parsing", "struct-parsing.rs");
		perform(conf);
	}

	@Test
	public void testEnumParsing() {
		TestConfiguration conf = TestHelpers.cfg("cfg/enum", "enum.rs");
		perform(conf);
	}

}
