package it.unipr.libraries.numeric;

import it.unipr.libraries.AutoDeref;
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
import it.unive.lisa.program.cfg.statement.PluggableStatement;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.operator.unary.NumericAbs;
import it.unive.lisa.type.Type;

/**
 * The absolute value of a signed integer or of a floating point number,
 * {@code x.abs()} (or {@code i32::abs(x)}), also through references to it
 * (e.g., {@code r.abs()}, with {@code r: &i32}, see {@link AutoDeref}). The
 * absolute value of the least value of an integer type (e.g., {@code i32::MIN})
 * overflows, which is not modeled, as for the other integer operations: the
 * integers are unbounded. As for the other floating point operations, NaN is
 * not modeled.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Abs extends UnaryExpression implements PluggableStatement {

	private Statement originating;

	/**
	 * Builds the expression.
	 *
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location where this expression is defined
	 * @param value    the number, or a reference to it
	 */
	public Abs(CFG cfg, CodeLocation location, Expression value) {
		super(cfg, location, "abs", AutoDeref.numericType(value.getStaticType()), value);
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
	public static Abs build(CFG cfg, CodeLocation location, Expression[] params) {
		return new Abs(cfg, location, params[0]);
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
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> values = AutoDeref.values(analysis, state, expr, this);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression value : values.getExecutionExpressions())
			for (Type type : analysis.getRuntimeTypesOf(values, value, this))
				if (type.isNumericType())
					result = result.lub(analysis.smallStepSemantics(values,
							new it.unive.lisa.symbolic.value.UnaryExpression(type, value, NumericAbs.INSTANCE,
									getLocation()),
							this));
				else
					// not a number: an unknown value
					result = result.lub(analysis.smallStepSemantics(values,
							new PushAny(getStaticType(), getLocation()), this));
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
