package it.unipr.cfg;

import it.unipr.cfg.type.numeric.floating.RustF32Type;
import it.unipr.cfg.type.numeric.floating.RustF64Type;
import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unipr.cfg.type.numeric.integer.signed.RustI32Type;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.UnaryExpression;
import it.unive.lisa.symbolic.value.operator.AdditionOperator;
import it.unive.lisa.symbolic.value.operator.DivisionOperator;
import it.unive.lisa.symbolic.value.operator.MultiplicationOperator;
import it.unive.lisa.symbolic.value.operator.RemainderOperator;
import it.unive.lisa.symbolic.value.operator.SubtractionOperator;
import it.unive.lisa.symbolic.value.operator.binary.BinaryOperator;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseAnd;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseOr;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseShiftLeft;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseShiftRight;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseXor;
import it.unive.lisa.symbolic.value.operator.binary.TypeConv;
import it.unive.lisa.symbolic.value.operator.unary.NumericNegation;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeTokenType;
import it.unive.lisa.type.Untyped;
import java.util.Collections;

/**
 * Used to statically infer the type of a expression given the types of the
 * subcomponents.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustTyper {

	/**
	 * Infers the static type of the binary expression.
	 * 
	 * @param left  the left-hand side of this expression
	 * @param right the right-hand side of this expression
	 * 
	 * @return {@link Untyped} if one of the expressions are {@link Untyped},
	 *             the common static type otherwise
	 */
	public static Type resultType(Expression left, Expression right) {
		if (left.getStaticType().equals(right.getStaticType()))
			return left.getStaticType();

		return Untyped.INSTANCE;
	}

	/**
	 * Infers the static type of the unary expression.
	 * 
	 * @param expr the left-hand side of this expression
	 * 
	 * @return {@link Untyped} if the expression is {@link Untyped}, the static
	 *             type otherwise
	 */
	public static Type resultType(Expression expr) {
		if (expr.getStaticType() instanceof Untyped)
			return Untyped.INSTANCE;

		return expr.getStaticType();
	}

	/**
	 * Gives a numeric type to the literals without a suffix in the given
	 * expression, which Rust infers from where the expression is (e.g.,
	 * {@code 2.5} is an {@code f32} in {@code let x: f32 = 2.5;}, {@code 5} is
	 * a {@code u8} in {@code let x: u8 = 5;}, and both are typed in
	 * {@code y + 2.5} with {@code y: f32}): the literals whose type is still to
	 * be inferred, and the negations and the arithmetic operations on them
	 * (e.g., {@code -2.5} and {@code 2.5 * 2.0}), and also the bitwise ones on
	 * integers (e.g., {@code 1 << 40} and {@code 0xF0 | 0x0F}, where the amount
	 * of a shift keeps its type). The other expressions (e.g., a variable whose
	 * type is still to be inferred, whose value is already computed) are kept.
	 * 
	 * @param expression the expression
	 * @param type       the type of the expression, which is given only if it
	 *                       is a floating point type ({@code f32} or
	 *                       {@code f64}) to a floating point literal, or an
	 *                       integer type (e.g., {@code u8}) to an integer one
	 * 
	 * @return the expression whose literals without a suffix have the type
	 */
	public static SymbolicExpression typeLiterals(
			SymbolicExpression expression,
			Type type) {
		boolean floating = type instanceof RustF32Type || type instanceof RustF64Type;
		boolean integral = type.isNumericType() && type.asNumericType().isIntegral()
				&& !(type instanceof RustUnconstrainedInt);
		Type literal = expression.getStaticType();
		if (!(floating && literal instanceof RustUnconstrainedFloat)
				&& !(integral && literal instanceof RustUnconstrainedInt))
			return expression;
		if (expression instanceof Constant constant)
			return new Constant(type, constant.getValue(), constant.getCodeLocation());
		if (expression instanceof UnaryExpression unary && unary.getOperator() == NumericNegation.INSTANCE)
			return new UnaryExpression(type, typeLiterals(unary.getExpression(), type), unary.getOperator(),
					unary.getCodeLocation());
		if (expression instanceof BinaryExpression binary) {
			BinaryOperator operator = binary.getOperator();
			SymbolicExpression right = binary.getRight();
			if (operator instanceof AdditionOperator || operator instanceof SubtractionOperator
					|| operator instanceof MultiplicationOperator || operator instanceof DivisionOperator
					|| operator instanceof RemainderOperator || (integral && (operator == BitwiseAnd.INSTANCE
							|| operator == BitwiseOr.INSTANCE || operator == BitwiseXor.INSTANCE)))
				right = typeLiterals(right, type);
			else if (!integral || (operator != BitwiseShiftLeft.INSTANCE && operator != BitwiseShiftRight.INSTANCE))
				return expression;
			return new BinaryExpression(type, typeLiterals(binary.getLeft(), type), right, operator,
					binary.getCodeLocation());
		}
		return expression;
	}

	/**
	 * Types an expression: if it is unconstrained (int or float), then this
	 * method returns it as correctly typed.
	 * 
	 * @param <A>                the kind of {@link AbstractLattice} of the
	 *                               analysis
	 * @param <D>                the kind of {@link AbstractDomain} of the
	 *                               analysis
	 * @param symbolicExpression the expression to type
	 * @param type               the type to cast to
	 * @param analysis           the analysis, providing the dynamic type of the
	 *                               expression
	 * @param state              the state where the expression is evaluated
	 * @param pp                 the program point where the expression is
	 *                               evaluated
	 * 
	 * @return the typed expression
	 * 
	 * @throws SemanticException if the dynamic type cannot be computed
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> SymbolicExpression type(
			SymbolicExpression symbolicExpression,
			Type type,
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			ProgramPoint pp)
			throws SemanticException {
		Type dynamicType = analysis.getDynamicTypeOf(state, symbolicExpression, pp);
		if (dynamicType instanceof RustUnconstrainedInt
				|| dynamicType instanceof RustUnconstrainedFloat) {

			Type correctType = type.commonSupertype(dynamicType);
			Constant typeCast = new Constant(new TypeTokenType(Collections.singleton(correctType)), correctType,
					symbolicExpression.getCodeLocation());

			return new BinaryExpression(RustI32Type.getInstance(), symbolicExpression, typeCast, TypeConv.INSTANCE,
					symbolicExpression.getCodeLocation());

		} else
			return symbolicExpression;
	}
}
