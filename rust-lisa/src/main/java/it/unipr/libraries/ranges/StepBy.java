package it.unipr.libraries.ranges;

import it.unipr.cfg.type.numeric.integer.unsigned.RustUsizeType;
import it.unipr.cfg.type.primitive.RustBooleanType;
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
import it.unive.lisa.program.cfg.statement.PluggableStatement;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonNe;

/**
 * A range stepped by an amount, {@code r.step_by(step)} (e.g.,
 * {@code (0..=20).step_by(5)}), that yields the start of the range and then the
 * values of the range that follow it by the amount. As the variable of a
 * {@code for} loop is any of the values that the iterator yields (see
 * {@link it.unipr.cfg.expression.RustNextCall}), and these are values of the
 * range, the stepped range is the range itself. A step of zero makes the
 * program panic, so that only the executions with the other steps go on.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class StepBy extends BinaryExpression implements PluggableStatement {

	private Statement originating;

	/**
	 * Builds the expression.
	 *
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location where this expression is defined
	 * @param range    the range
	 * @param step     the amount of the step
	 */
	public StepBy(CFG cfg, CodeLocation location, Expression range, Expression step) {
		super(cfg, location, "step_by", range.getStaticType(), range, step);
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
	public static StepBy build(CFG cfg, CodeLocation location, Expression[] params) {
		return new StepBy(cfg, location, params[0], params[1]);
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
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> nonZero = analysis.assume(state,
				new it.unive.lisa.symbolic.value.BinaryExpression(RustBooleanType.getInstance(), right,
						new Constant(RustUsizeType.getInstance(), 0, getLocation()), ComparisonNe.INSTANCE,
						getLocation()),
				this, this);
		return analysis.smallStepSemantics(nonZero, left, this);
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
