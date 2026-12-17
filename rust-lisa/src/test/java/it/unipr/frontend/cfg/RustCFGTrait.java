package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGTrait extends RustLiSATestExecutor {

	@Test
	public void testTraitDefinition() {
		TestConfiguration conf = TestHelpers.cfg("cfg/trait-definition", "trait-definition.rs");
		perform(conf);
	}

	@Test
	public void testTraitImplementation() {
		TestConfiguration conf = TestHelpers.cfg("cfg/trait-implementation", "trait-implementation.rs");
		perform(conf);
	}

	@Test
	public void testTrait() {
		TestConfiguration conf = TestHelpers.cfg("cfg/trait", "trait.rs");
		perform(conf);
	}

	@Test
	public void testTraitConstants() {
		TestConfiguration conf = TestHelpers.cfg("cfg/trait-constants", "trait-constants.rs");
		perform(conf);
	}
}
