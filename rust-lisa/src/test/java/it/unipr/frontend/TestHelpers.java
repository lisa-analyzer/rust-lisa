package it.unipr.frontend;

import it.unive.lisa.DefaultConfiguration;
import it.unive.lisa.analysis.heap.pointbased.PointBasedHeap;
import it.unive.lisa.interprocedural.ReturnTopPolicy;
import it.unive.lisa.interprocedural.context.ContextBasedAnalysis;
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
	 * Configuration of the analysis tests: monolithic heap, intervals and
	 * inferred types.
	 *
	 * @param testDir     the folder of the test, under {@code rust-testcases}
	 * @param programFile the Rust program to analyze, inside {@code testDir}
	 *
	 * @return the configuration
	 */
	public static TestConfiguration analysis(String testDir, String programFile) {
		TestConfiguration conf = createConfiguration(testDir, programFile);
		conf.analysis = DefaultConfiguration.defaultAbstractDomain();
		return conf;
	}

	/**
	 * Configuration of the analysis tests on the heap: point-based heap,
	 * intervals and inferred types.
	 *
	 * @param testDir     the folder of the test, under {@code rust-testcases}
	 * @param programFile the Rust program to analyze, inside {@code testDir}
	 *
	 * @return the configuration
	 */
	public static TestConfiguration pointBased(String testDir, String programFile) {
		TestConfiguration conf = createConfiguration(testDir, programFile);
		conf.analysis = DefaultConfiguration.simpleDomain(
				new PointBasedHeap(),
				DefaultConfiguration.defaultValueDomain(),
				DefaultConfiguration.defaultTypeDomain());
		return conf;
	}

	/**
	 * Configuration of the interprocedural tests: the domain of
	 * {@link #pointBased(String, String)}, with a fully context-sensitive
	 * interprocedural analysis.
	 *
	 * @param testDir     the folder of the test, under {@code rust-testcases}
	 * @param programFile the Rust program to analyze, inside {@code testDir}
	 *
	 * @return the configuration
	 */
	public static TestConfiguration interprocedural(String testDir, String programFile) {
		TestConfiguration conf = pointBased(testDir, programFile);
		conf.interproceduralAnalysis = new ContextBasedAnalysis<>(-1);
		return conf;
	}

	private static TestConfiguration createConfiguration(String testDir, String programFile) {
		TestConfiguration conf = new TestConfiguration();
		conf.testDir = testDir;
		conf.programFile = programFile;
		conf.outputs.add(new JSONResults<>());
		conf.callGraph = DefaultConfiguration.defaultCallGraph();
		conf.interproceduralAnalysis = DefaultConfiguration.defaultInterproceduralAnalysis();
		conf.openCallPolicy = ReturnTopPolicy.INSTANCE;
		conf.compareWithOptimization = false;
		// conf.forceUpdate = true;
		return conf;
	}
}
