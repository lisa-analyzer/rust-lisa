package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGDeclarations extends RustLiSATestExecutor {

	@Test
	public void testMutableDeclaration() {
		TestConfiguration conf = TestHelpers.cfg("cfg/mutable-variable-declaration", "mutable-variable-declaration.rs");
		perform(conf);
	}

	@Test
	public void testSimpleDeclaration() {
		TestConfiguration conf = TestHelpers.cfg("cfg/variable-declaration", "variable-declaration.rs");
		perform(conf);
	}

	@Test
	public void testSimpleOperationDeclaration() {
		TestConfiguration conf = TestHelpers.cfg("cfg/simple-operation-variable-declaration",
				"simple-operation-variable-declaration.rs");
		perform(conf);
	}

}
