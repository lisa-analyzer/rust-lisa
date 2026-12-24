package it.unipr.frontend;

import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustForeignType;
import it.unipr.cfg.type.composite.RustRangeType;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.RustTraitType;
import it.unipr.cfg.type.composite.RustTupleType;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.cfg.type.primitive.RustPointerType;
import it.unive.lisa.AnalysisExecutionException;
import it.unive.lisa.program.Program;
import it.unive.lisa.util.testing.AnalysisTestExecutor;
import it.unive.lisa.util.testing.TestConfiguration;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Executes RustLiSA tests: the Rust program of each test is read from
 * {@value #EXPECTED_RESULTS_DIR}, together with the expected results, while the
 * actual results are dumped in {@value #ACTUAL_RESULTS_DIR}.
 */
public abstract class RustLiSATestExecutor extends AnalysisTestExecutor {

	protected static final String EXPECTED_RESULTS_DIR = "rust-testcases";
	protected static final String ACTUAL_RESULTS_DIR = "rust-outputs";

	public RustLiSATestExecutor() {
		super(EXPECTED_RESULTS_DIR, ACTUAL_RESULTS_DIR);
	}

	/**
	 * Clears the Rust types registered by previously parsed programs.
	 */
	public static void clearTypes() {
		RustStructType.clearAll();
		RustArrayType.clearAll();
		RustTupleType.clearAll();
		RustRangeType.clearAll();
		RustEnumType.clearAll();
		RustTraitType.clearAll();
		RustPointerType.clearAll();
		RustForeignType.clearAll();
	}

	@Override
	public Program readProgram(TestConfiguration conf, Path target) {
		// every test starts from the types of its own program only
		clearTypes();
		try {
			return RustFrontend.processFile(target.toString());
		} catch (IOException e) {
			throw new AnalysisExecutionException("Cannot parse the input program", e);
		}
	}
}
