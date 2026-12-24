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
	 * The location of the {@code &&} of this expression, where the temporary
	 * location of the inner reference is.
	 */
	private final CodeLocation operator;

	/**
	 * Builds the unary double ref expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param operator the location of the {@code &&} of this expression
	 * @param expr     the inner expression
	 * @param mutable  the mutability of the inner reference
	 */
	public RustDoubleRefExpression(CFG cfg, CodeLocation location, CodeLocation operator,
			Expression expr, boolean mutable) {
		super(cfg, location, "&&", new RustReferenceType(new RustReferenceType(Untyped.INSTANCE, mutable), false),
				expr);
		this.mutable = mutable;
		this.operator = operator;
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
		// at the &&, which the outer reference points to, while the temporary
		// location of a value that is not in memory (e.g., 5 in &&5) is at the
		// operand (as this expression ends at the same token as the operand,
		// the two have the same location)
		Expression operand = getSubExpression();
		AnalysisState<A> inner = RustRefExpression.reference(analysis, state, expr, mutable, operand,
				operand.getLocation());
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression reference : inner.getExecutionExpressions())
			result = result.lub(RustRefExpression.reference(analysis, inner, reference, false, this, operator));
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
