package it.unipr.frontend.cfg;

import it.unipr.frontend.RustLiSATestExecutor;
import it.unipr.frontend.TestHelpers;
import it.unive.lisa.util.testing.TestConfiguration;
import org.junit.jupiter.api.Test;

public class RustCFGFieldExistance extends RustLiSATestExecutor {

	@Test
	public void testFieldExistance() {
		TestConfiguration conf = TestHelpers.cfg("cfg/field-existance", "field-existance.rs");
		perform(conf);
	}

	@Test
	public void testErrorMissingField() {
		TestConfiguration conf = TestHelpers.cfg("cfg/error-missing-field", "error-missing-field.rs");
		try {
			perform(conf);
		} catch (UnsupportedOperationException e) {
			// We want to catch exactly this type of error, all good here
			if (!(e.getMessage().contains("Use of undeclared struct field in"))) {
				throw new IllegalArgumentException();
			}
		}
	}

}
