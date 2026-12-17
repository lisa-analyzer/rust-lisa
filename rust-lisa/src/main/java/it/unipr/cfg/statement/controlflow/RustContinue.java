package it.unipr.cfg.statement.controlflow;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.edge.Edge;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.util.collections.CollectionUtilities;
import it.unive.lisa.util.datastructures.graph.GraphVisitor;
import java.util.Objects;

/**
 * The Rust {@code continue} expression, with an optional label: it skips to the
 * next iteration of the loop it belongs to (the innermost one, or the one with
 * the given label). It is an expression, as {@code continue} can be used where
 * Rust expects an expression (e.g., as the last expression of a block), and its
 * only effect is on the control flow: its outgoing edge is set when the loop is
 * built (see {@link it.unive.lisa.util.frontend.ControlFlowTracker}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustContinue extends Expression {

	private final String label;

	/**
	 * Builds the {@code continue} expression.
	 * 
	 * @param cfg      the cfg in which this expression lies
	 * @param location the location of this expression
	 * @param label    the label of the loop (e.g., {@code 'outer}), or
	 *                     {@code null} for the innermost loop
	 */
	public RustContinue(CFG cfg, CodeLocation location, String label) {
		super(cfg, location);
		this.label = label;
	}

	/**
	 * Yields the label of the loop of this expression.
	 * 
	 * @return the label, or {@code null} for the innermost loop
	 */
	public String getLabel() {
		return label;
	}

	@Override
	public boolean continuesControlFlow() {
		return true;
	}

	@Override
	public <V> boolean accept(GraphVisitor<CFG, Statement, Edge, V> visitor, V tool) {
		return visitor.visit(tool, getCFG(), this);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemantics(
			AnalysisState<A> entryState,
			InterproceduralAnalysis<A, D> interprocedural,
			StatementStore<A> expressions)
			throws SemanticException {
		return entryState;
	}

	@Override
	protected int compareSameClass(Statement o) {
		return CollectionUtilities.nullSafeCompare(true, label, ((RustContinue) o).label, String::compareTo);
	}

	@Override
	public int hashCode() {
		return 31 * super.hashCode() + Objects.hashCode(label);
	}

	@Override
	public boolean equals(Object obj) {
		return super.equals(obj) && Objects.equals(label, ((RustContinue) obj).label);
	}

	@Override
	public String toString() {
		return "continue" + (label != null ? " " + label : "");
	}
}
