package it.unipr.cfg.expression.comparison;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unipr.cfg.type.primitive.RustBooleanType;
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
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGe;
import it.unive.lisa.type.Type;

/**
 * Rust greater-equal expression (e.g., x >= y).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustGreaterEqualExpression extends BinaryExpression {

	/**
	 * Builds the greater-equal expression.
	 *
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustGreaterEqualExpression(CFG cfg, CodeLocation location,
			Expression left, Expression right) {
		super(cfg, location, ">=", RustBooleanType.getInstance(), left, right);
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
		// the operands might be references (e.g., r + 1, with r: &i32)
		return AutoDeref.onValues(analysis, state, left, right, this, getStaticType(),
				(values, leftValue, rightValue) -> onValues(analysis, values, leftValue, rightValue));
	}

	/**
	 * Yields the result of this operator on the given values of its operands.
	 */
	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> onValues(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right)
			throws SemanticException {
		AnalysisState<A> result = state.bottomExecution();

		for (Type leftType : analysis.getRuntimeTypesOf(state, left, this))
			for (Type rightType : analysis.getRuntimeTypesOf(state, right, this)) {
				Type correctType = leftType;
				if (rightType.isNumericType()
						&& ((leftType instanceof RustUnconstrainedInt) || (leftType instanceof RustUnconstrainedFloat)))
					correctType = rightType;

				if (leftType.canBeAssignedTo(correctType) && rightType.canBeAssignedTo(correctType))
					result = result
							.lub(analysis.smallStepSemantics(state,
									new it.unive.lisa.symbolic.value.BinaryExpression(getStaticType(),
											RustTyper.typeLiterals(left, rightType),
											RustTyper.typeLiterals(right, leftType), ComparisonGe.INSTANCE,
											getLocation()),
									this));
			}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
