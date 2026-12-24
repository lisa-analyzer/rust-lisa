package it.unipr;

import it.unipr.analysis.heap.RustPointBasedHeap;
import it.unipr.analysis.value.RustNumericInterval;
import it.unipr.frontend.RustFrontend;
import it.unipr.frontend.interprocedural.RustCallGraph;
import it.unipr.frontend.interprocedural.RustEntryStateContextBasedAnalysis;
import it.unive.lisa.AnalysisException;
import it.unive.lisa.DefaultConfiguration;
import it.unive.lisa.LiSA;
import it.unive.lisa.interprocedural.ReturnTopPolicy;
import it.unive.lisa.outputs.HtmlResults;
import it.unive.lisa.outputs.JSONReportDumper;
import it.unive.lisa.outputs.JSONResults;
import it.unive.lisa.program.Program;
import java.io.IOException;

/**
 * RustLiSA static analyzer build upon LiSA.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustLiSA {

	/**
	 * RustLiSA entry point.
	 * 
	 * @param args arguments
	 * 
	 * @throws AnalysisException if anything goes wrong during the analysis
	 * @throws IOException       if anything goes wrong during reading the file
	 */
	public static void main(String[] args) throws AnalysisException, IOException {
		Program program = RustFrontend.processFile(args[0]);

		// field-sensitive point-based heap, intervals (with the integer
		// divisions, remainders and shifts of Rust) and inferred types, with
		// the RTA call graph of Rust and a fully context-sensitive
		// interprocedural analysis, that unrolls the recursive calls up to 200
		// frames and 1000 calls for each function; calls to code that is not
		// in the program return an unknown value
		DefaultConfiguration conf = new DefaultConfiguration();
		conf.analysis = DefaultConfiguration.simpleDomain(
				new RustPointBasedHeap(),
				new RustNumericInterval(),
				DefaultConfiguration.defaultTypeDomain());
		conf.callGraph = new RustCallGraph();
		conf.interproceduralAnalysis = new RustEntryStateContextBasedAnalysis<>(200, 1000);
		conf.openCallPolicy = ReturnTopPolicy.INSTANCE;
		conf.outputs.add(new JSONReportDumper());
		conf.outputs.add(new JSONResults<>());
		conf.outputs.add(new HtmlResults<>(false));
		conf.workdir = "output";

		LiSA lisa = new LiSA(conf);
		lisa.run(program);
	}
}
