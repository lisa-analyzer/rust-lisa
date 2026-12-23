package it.unipr.libraries.cmp;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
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
import it.unive.lisa.symbolic.value.operator.binary.BinaryOperator;
import it.unive.lisa.type.Type;

/**
 * The greatest or the least of two values: {@code std::cmp::max(a, b)}, the
 * methods of {@code Ord} of the integers (e.g., {@code a.max(b)}, or
 * {@code i32::max(a, b)}), and the ones of the floating point numbers (e.g.,
 * {@code x.max(y)}, with {@code x: f64}). The result is one of the two values:
 * for two numbers, it is the value of the numeric operator of the extremum
 * (e.g., {@link it.unive.lisa.symbolic.value.operator.binary.NumericMax}), that
 * is exact as the two values are equal when they are not ordered (NaN is not
 * modeled, as for the other floating point operations); for values of other
 * types (e.g., strings, or the references of {@code r.max(s)}, with
 * {@code r, s: &i32}, that is the {@code max} of {@code &i32}), it is either of
 * the two.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public abstract class Extremum extends BinaryExpression implements PluggableStatement {

	private Statement originating;

	/**
	 * Builds the extremum.
	 *
	 * @param cfg       the cfg that this expression belongs to
	 * @param location  the location where this expression is defined
	 * @param construct the name of the function computing the extremum
	 * @param left      the first value
	 * @param right     the second value
	 */
	protected Extremum(CFG cfg, CodeLocation location, String construct, Expression left, Expression right) {
		super(cfg, location, construct, RustTyper.resultType(left, right), left, right);
	}

	/**
	 * Yields the numeric operator computing the extremum of two integers.
	 *
	 * @return the operator
	 */
	protected abstract BinaryOperator operator();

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
		AnalysisState<A> result = state.bottomExecution();
		for (Type leftType : analysis.getRuntimeTypesOf(state, left, this))
			for (Type rightType : analysis.getRuntimeTypesOf(state, right, this)) {
				Type correctType = leftType;
				if (rightType.isNumericType()
						&& ((leftType instanceof RustUnconstrainedInt) || (leftType instanceof RustUnconstrainedFloat)))
					correctType = rightType;

				if (leftType.isNumericType() && rightType.isNumericType() && leftType.canBeAssignedTo(correctType)
						&& rightType.canBeAssignedTo(correctType))
					result = result.lub(analysis.smallStepSemantics(state,
							new it.unive.lisa.symbolic.value.BinaryExpression(correctType, left, right, operator(),
									getLocation()),
							this));
				else
					// either of the two values
					result = result.lub(analysis.smallStepSemantics(state, left, this))
							.lub(analysis.smallStepSemantics(state, right, this));
			}
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
