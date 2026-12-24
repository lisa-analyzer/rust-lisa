package it.unipr.libraries.ranges;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.PluggableStatement;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;

/**
 * The reverse of a range, {@code r.rev()} (e.g., {@code (0..10).rev()}), that
 * yields the values of the range from the last one. As the variable of a
 * {@code for} loop is any of the values that the iterator yields, regardless of
 * their order (see {@link it.unipr.cfg.expression.RustNextCall}), the reverse
 * of a range is the range itself.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Rev extends UnaryExpression implements PluggableStatement {

	private Statement originating;

	/**
	 * Builds the expression.
	 *
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location where this expression is defined
	 * @param range    the range
	 */
	public Rev(CFG cfg, CodeLocation location, Expression range) {
		super(cfg, location, "rev", range.getStaticType(), range);
	}

	/**
	 * Builds the expression standing for a call to the method.
	 *
	 * @param cfg      the cfg of the call
	 * @param location the location of the call
	 * @param params   the parameters of the call
	 *
	 * @return the expression
	 */
	public static Rev build(CFG cfg, CodeLocation location, Expression[] params) {
		return new Rev(cfg, location, params[0]);
	}

	@Override
	public void setOriginatingStatement(Statement st) {
		originating = st;
	}

	/**
	 * Yields the call that this expression stands for.
	 *
	 * @return the call
	 */
	public Statement getOriginatingStatement() {
		return originating;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		return interprocedural.getAnalysis().smallStepSemantics(state, expr, this);
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
