package it.unipr.cfg.expression.unary;

import it.unipr.cfg.expression.binary.RustRangeExpression;
import it.unipr.cfg.type.composite.RustRangeType;
import it.unipr.cfg.type.composite.RustRangeType.Kind;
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

/**
 * Rust range from expression (e.g., x..), whose value is a range on the stack
 * with the field {@code start} (see {@link RustRangeType}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustRangeFromExpression extends UnaryExpression {

	/**
	 * Builds the range from expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner
	 */
	public RustRangeFromExpression(CFG cfg, CodeLocation location,
			Expression expr) {
		super(cfg, location, "..", RustRangeType.lookup(new RustRangeType(expr.getStaticType(), Kind.RANGE_FROM)),
				expr);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		return RustRangeExpression.allocate(interprocedural.getAnalysis(), state, this, expr, null);
	}

	@Override
	public String toString() {
		return getSubExpression() + "..";
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
