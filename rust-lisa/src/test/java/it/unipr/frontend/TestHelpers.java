package it.unipr.frontend;

import it.unipr.analysis.heap.RustPointBasedHeap;
import it.unipr.analysis.value.RustNumericInterval;
import it.unipr.frontend.interprocedural.RustCallGraph;
import it.unipr.frontend.interprocedural.RustEntryStateContextBasedAnalysis;
import it.unive.lisa.DefaultConfiguration;
import it.unive.lisa.interprocedural.ReturnTopPolicy;
import it.unive.lisa.outputs.JSONInputs;
import it.unive.lisa.outputs.JSONResults;
import it.unive.lisa.util.testing.TestConfiguration;

/**
 * Configurations of the RustLiSA tests.
 */
public class TestHelpers {

	/**
	 * Configuration of the tests on the structure of the CFGs: no analysis is
	 * run, and the input CFGs are dumped.
	 * 
	 * @param testDir     the folder of the test, under {@code rust-testcases}
	 * @param programFile the Rust program to analyze, inside {@code testDir}
	 * 
	 * @return the configuration
	 */
	public static TestConfiguration cfg(String testDir, String programFile) {
		TestConfiguration conf = createConfiguration(testDir, programFile);
		conf.outputs.add(new JSONInputs());
		conf.analysis = null;
		return conf;
	}

	/**
	 * Configuration of the analysis tests: field-sensitive point-based heap,
	 * intervals (with the integer divisions, remainders and shifts of Rust, see
	 * {@link RustNumericInterval}) and inferred types.
	 *
	 * @param testDir     the folder of the test, under {@code rust-testcases}
	 * @param programFile the Rust program to analyze, inside {@code testDir}
	 *
	 * @return the configuration
	 */
	public static TestConfiguration analysis(String testDir, String programFile) {
		TestConfiguration conf = createConfiguration(testDir, programFile);
		conf.analysis = DefaultConfiguration.simpleDomain(
				new RustPointBasedHeap(),
				new RustNumericInterval(),
				DefaultConfiguration.defaultTypeDomain());
		return conf;
	}

	/**
	 * Configuration of the interprocedural tests: the domain of
	 * {@link #analysis(String, String)}, with a fully context-sensitive
	 * interprocedural analysis, that unrolls the recursive calls up to 200
	 * frames and 1000 calls for each function (see
	 * {@link RustEntryStateContextBasedAnalysis}).
	 *
	 * @param testDir     the folder of the test, under {@code rust-testcases}
	 * @param programFile the Rust program to analyze, inside {@code testDir}
	 *
	 * @return the configuration
	 */
	public static TestConfiguration interprocedural(String testDir, String programFile) {
		TestConfiguration conf = analysis(testDir, programFile);
		conf.interproceduralAnalysis = new RustEntryStateContextBasedAnalysis<>(200, 1000);
		return conf;
	}

	private static TestConfiguration createConfiguration(String testDir, String programFile) {
		TestConfiguration conf = new TestConfiguration();
		conf.testDir = testDir;
		conf.programFile = programFile;
		conf.outputs.add(new JSONResults<>());
		conf.callGraph = new RustCallGraph();
		conf.interproceduralAnalysis = DefaultConfiguration.defaultInterproceduralAnalysis();
		conf.openCallPolicy = ReturnTopPolicy.INSTANCE;
		conf.compareWithOptimization = false;
		// conf.forceUpdate = true;
		return conf;
	}
}
