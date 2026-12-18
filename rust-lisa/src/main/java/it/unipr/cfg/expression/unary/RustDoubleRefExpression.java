package it.unipr.cfg.expression.unary;

import it.unipr.cfg.type.composite.RustReferenceType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.type.Untyped;

/**
 * Rust unary double ref expression (e.g., {@code &&x}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustDoubleRefExpression extends UnaryExpression {

	private final boolean mutable;

	/**
	 * Builds the unary double ref expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner expression
	 * @param mutable  the mutability of the inner reference
	 */
	public RustDoubleRefExpression(CFG cfg, CodeLocation location,
			Expression expr, boolean mutable) {
		super(cfg, location, "&&", new RustReferenceType(new RustReferenceType(Untyped.INSTANCE, mutable), false),
				expr);
		this.mutable = mutable;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		// &&x is &(&x): the inner reference is stored in a temporary location
		// (built at the location of the operand, as the outer reference
		// might need its own one), which the outer reference points to
		AnalysisState<A> inner = RustRefExpression.reference(analysis, state, expr, mutable, getSubExpression());
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression reference : inner.getExecutionExpressions())
			result = result.lub(RustRefExpression.reference(analysis, inner, reference, false, this));
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
