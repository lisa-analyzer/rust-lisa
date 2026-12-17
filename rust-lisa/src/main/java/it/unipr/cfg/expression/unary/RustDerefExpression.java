package it.unipr.cfg.expression.unary;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.type.PointerType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;

/**
 * Rust unary deref expression (e.g., *x).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustDerefExpression extends UnaryExpression {

	/**
	 * Builds the unary deref expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner
	 */
	public RustDerefExpression(CFG cfg, CodeLocation location, Expression expr) {
		super(cfg, location, "*", expr.getStaticType().equals(Untyped.INSTANCE) ? Untyped.INSTANCE
				: ((PointerType) expr.getStaticType()).getInnerType(), expr);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		AnalysisState<A> result = state.bottomExecution();
		for (Type type : analysis.getRuntimeTypesOf(state, expr, this)) {
			Type inner = type.isPointerType() ? type.asPointerType().getInnerType() : type;
			HeapDereference deref = new HeapDereference(inner, expr, getLocation());
			AnalysisState<A> sem = analysis.smallStepSemantics(state, deref, this);
			// the result is the dereferenced memory locations: assigning
			// them follows the pointers they might contain, while a
			// dereference would yield the location itself
			ExpressionSet locations = analysis.rewrite(sem, deref, this);
			result = result.lub(sem.withExecutionExpressions(locations));
		}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
