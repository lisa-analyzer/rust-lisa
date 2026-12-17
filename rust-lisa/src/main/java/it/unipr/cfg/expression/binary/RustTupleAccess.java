package it.unipr.cfg.expression.binary;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;

/**
 * Rust tuple access expression (e.g., x.y).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustTupleAccess extends BinaryExpression {

	/**
	 * Builds the tuple access expression.
	 * 
	 * @param cfg        the {@link CFG} where this expression lies
	 * @param location   the location where this expression is defined
	 * @param identifier the identifier of the tuple
	 * @param access     the expression that lead to the integer position
	 */
	public RustTupleAccess(CFG cfg, CodeLocation location, Expression identifier,
			Expression access) {
		// TODO: need to change type of this expression
		// once we have modeled Rust types
		super(cfg, location, ".", identifier, access);
	}

	@Override
	public String toString() {
		return getLeft() + "." + getRight();
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		AnalysisState<A> result = state.bottomExecution();

		AnalysisState<A> stateModifiedLeft = analysis.smallStepSemantics(state, left, this);
		for (SymbolicExpression expression : stateModifiedLeft.getExecutionExpressions()) {
			HeapDereference deref = new HeapDereference(getStaticType(), expression, getLocation());
			AccessChild access = new AccessChild(getStaticType(), deref, right, getLocation());

			AnalysisState<A> tmp = analysis.smallStepSemantics(stateModifiedLeft, access, this);

			result = result.lub(tmp);
		}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
