package it.unipr.cfg.expression.binary.bitwise;

import it.unipr.cfg.RustTyper;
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
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseShiftLeft;
import it.unive.lisa.symbolic.value.operator.binary.TypeConv;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeTokenType;
import it.unive.lisa.type.Untyped;
import java.util.Collections;
import java.util.Set;

/**
 * Rust left shift expression (e.g., {@code x << y}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustLeftShiftExpression extends BinaryExpression {

	/**
	 * Builds the left shift expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustLeftShiftExpression(CFG cfg, CodeLocation location,
			Expression left, Expression right) {
		// TODO: need to change type of this expression
		// once we have modeled Rust types
		super(cfg, location, "<<", RustTyper.resultType(left, right), left, right);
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
		return AutoDeref.onValues(analysis, state, left, right, this, Untyped.INSTANCE,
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

		// Rust shifts an integer by an integer of any type (e.g., x << y, with
		// x: u8 and y: i32), yielding an integer of the type of the shifted one
		Set<Type> amounts = analysis.getRuntimeTypesOf(state, right, this);
		if (amounts.stream().anyMatch(RustLeftShiftExpression::isInteger))
			for (Type leftType : analysis.getRuntimeTypesOf(state, left, this))
				if (isInteger(leftType)) {
					// an amount of another type is converted to the one of the
					// shifted integer (keeping its value), so that the result
					// has that type as well
					SymbolicExpression amount = right;
					if (amounts.stream().anyMatch(type -> !type.canBeAssignedTo(leftType)))
						amount = new it.unive.lisa.symbolic.value.BinaryExpression(leftType, right,
								new Constant(new TypeTokenType(Collections.singleton(leftType)), leftType,
										getLocation()),
								TypeConv.INSTANCE, getLocation());
					result = result.lub(analysis.smallStepSemantics(state,
							new it.unive.lisa.symbolic.value.BinaryExpression(leftType, left, amount,
									BitwiseShiftLeft.INSTANCE, getLocation()),
							this));
				}

		return result;
	}

	/**
	 * Yields whether the values of the given type are integers.
	 */
	private static boolean isInteger(Type type) {
		return type.isNumericType() && type.asNumericType().isIntegral();
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
