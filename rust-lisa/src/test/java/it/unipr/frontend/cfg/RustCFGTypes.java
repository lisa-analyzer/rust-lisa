package it.unipr.frontend.cfg;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unipr.frontend.RustFrontend;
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

	@Test
	public void testClosures() {
		clearTypes();
		UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
				() -> RustFrontend.processFile(EXPECTED_RESULTS_DIR + "/cfg/closures/closures.rs"));
		assertTrue(e.getMessage().startsWith("Closures are not supported: ||c+=1 at"), e.getMessage());
	}

	@Test
	public void testSyntaxErrors() {
		clearTypes();
		UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
				() -> RustFrontend.processFile(EXPECTED_RESULTS_DIR + "/cfg/syntax-errors/syntax-errors.rs"));
		assertTrue(e.getMessage().endsWith("syntax-errors.rs':2:14: extraneous input '6' expecting ';'"),
				e.getMessage());
	}

}
