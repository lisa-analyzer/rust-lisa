package it.unipr.cfg.expression.unary;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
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
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.type.Untyped;

/**
 * Rust range to expression (e.g., ..x), or inclusive range to expression, whose
 * end is in the range (e.g., ..=x).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustRangeToExpression extends UnaryExpression {

	private final boolean inclusive;

	/**
	 * Builds the range to expression.
	 * 
	 * @param cfg       the {@link CFG} where this expression lies
	 * @param location  the location where this expression is defined
	 * @param expr      the end of the range
	 * @param inclusive whether the end is in the range (e.g., ..=x)
	 */
	public RustRangeToExpression(CFG cfg, CodeLocation location,
			Expression expr, boolean inclusive) {
		// TODO: need to change type of this expression
		// once we have modeled Rust types
		super(cfg, location, inclusive ? "..=" : "..", Untyped.INSTANCE, expr);
		this.inclusive = inclusive;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		// TODO too coarse
		// an unknown value: setting the whole state to top would lose the
		// values of all the variables
		return interprocedural.getAnalysis().smallStepSemantics(state, new PushAny(getStaticType(), getLocation()),
				this);
	}

	@Override
	public String toString() {
		return (inclusive ? "..=" : "..") + getSubExpression();
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return Boolean.compare(inclusive, ((RustRangeToExpression) o).inclusive);
	}
}
