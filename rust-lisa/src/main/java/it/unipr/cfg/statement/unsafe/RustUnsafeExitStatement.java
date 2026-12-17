package it.unipr.cfg.statement.unsafe;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.edge.Edge;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.value.Skip;
import it.unive.lisa.util.datastructures.graph.GraphVisitor;

/**
 * Rust unsafe exiting statement.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustUnsafeExitStatement extends Statement {

	private final RustUnsafeEnterStatement enter;

	/**
	 * Constructs a {@link RustUnsafeExitStatement}.
	 * 
	 * @param cfg      the cfg in which this statement will be put
	 * @param location the location in the program
	 * @param enter    the unsafe entry block of reference
	 */
	public RustUnsafeExitStatement(CFG cfg, CodeLocation location, RustUnsafeEnterStatement enter) {
		super(cfg, location);
		this.enter = enter;
	}

	/**
	 * Yields the {@link RustUnsafeEnterStatement} block of reference.
	 * 
	 * @return the unsafe entry block of reference
	 */
	public RustUnsafeEnterStatement getEnter() {
		return enter;
	}

	@Override
	public <V> boolean accept(GraphVisitor<CFG, Statement, Edge, V> visitor, V tool) {
		// TODO too coarse for now
		return visitor.visit(tool, getCFG(), this);
	}

	@Override
	public String toString() {
		return "Unsafe exit";
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemantics(
			AnalysisState<A> entryState,
			InterproceduralAnalysis<A, D> interprocedural,
			StatementStore<A> expressions)
			throws SemanticException {
		// TODO Too coarse for now
		return interprocedural.getAnalysis().smallStepSemantics(entryState, new Skip(getLocation()), this);
	}

	@Override
	protected int compareSameClass(Statement o) {
		return enter.compareTo(((RustUnsafeExitStatement) o).enter);
	}
}
