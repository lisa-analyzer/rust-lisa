package it.unipr.analysis.value;

import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.SemanticOracle;
import it.unive.lisa.analysis.nonrelational.value.ValueEnvironment;
import it.unive.lisa.analysis.numeric.Interval;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.operator.AdditionOperator;
import it.unive.lisa.symbolic.value.operator.DivisionOperator;
import it.unive.lisa.symbolic.value.operator.MultiplicationOperator;
import it.unive.lisa.symbolic.value.operator.RemainderOperator;
import it.unive.lisa.symbolic.value.operator.SubtractionOperator;
import it.unive.lisa.symbolic.value.operator.binary.BinaryOperator;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseShiftLeft;
import it.unive.lisa.symbolic.value.operator.binary.BitwiseShiftRight;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGt;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLt;
import it.unive.lisa.type.Type;
import it.unive.lisa.util.numeric.IntInterval;
import it.unive.lisa.util.numeric.MathNumber;
import it.unive.lisa.util.numeric.MathNumberConversionException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * The interval domain of LiSA, where the integer divisions, their remainders
 * and the shifts of integers are the ones of Rust. An integer division is
 * rounded toward zero (e.g., {@code 7 / 2} is {@code 3} and {@code -7 / 2} is
 * {@code -3}), and its remainder has the sign of the dividend (e.g.,
 * {@code 7 % 2} is {@code 1} and {@code -7 % 2} is {@code -1}). An integer
 * division by zero makes the program panic, so only the executions with the
 * other divisors go on (e.g., {@code 7 / k} is in {@code [1, 7]} with {@code k}
 * in {@code [0, 5]}, and the division of a value by {@code 0} is bottom). The
 * divisions of floating point values are the ones of LiSA, while their
 * remainders are bounded by the dividend and the divisor as the integer ones,
 * without being integers (e.g., {@code x % 2.0} is in {@code [0, 2]} with
 * {@code x} in {@code [7, 8]}). A floating point division by zero does not
 * panic: it is an infinity with the signs of the dividend and of the zero
 * (e.g., {@code 7.0 / 0.0} is infinity and {@code 7.0 / -0.0} is minus
 * infinity), or NaN ({@code 0.0 / 0.0}, as an infinity divided by another one),
 * and the remainder by zero, or of an infinity, is NaN. As NaN and the sign of
 * zero are not modeled, a floating point division by divisors that include
 * zero, or of an unbounded value by an unbounded divisor, is unknown, and so is
 * a floating point remainder by divisors that include zero, or of an unbounded
 * value. A floating point literal out of the range of its type, which is an
 * infinity, is unknown too. The sums, differences, products and quotients of
 * floating point values, and the conversions to them, are the exact ones
 * rounded outward to the values of their types (e.g., {@code 1e16 + 1.0} is in
 * {@code [1e16, 1e16 + 2]} with {@code f64}, as {@code 1e16 + 1} is not an
 * {@code f64}, and {@code 16777217 as f32} is in {@code [16777216, 16777218]}),
 * as the bounds of a literal without a suffix are, whose type might be
 * {@code f32} or {@code f64} (e.g., {@code 16777217.0} is in
 * {@code [16777216, 16777218]}). Of the shifts, {@code x << k} is
 * {@code x * 2^k}, and {@code x >> k} is {@code x / 2^k} rounded down (an
 * arithmetic shift, e.g., {@code 5 >> 1} is {@code 2} and {@code -5 >> 1} is
 * {@code -3}). A negative amount makes the program panic (in debug builds), so
 * only the executions with the other amounts go on, and the shift of a value by
 * amounts that are all negative is bottom. As integer overflows are not modeled
 * (integers are unbounded), an amount is not bounded by the number of bits of
 * the shifted integer: the powers of two are computed up to the amount
 * {@value #MAX_AMOUNT} (the bits of the widest Rust integers), and beyond it a
 * value is bounded by the limits of its shifts (e.g., {@code 5 >> k} is
 * {@code 0} with {@code k} in {@code [200, 300]}, and it is in {@code [0, 5]}
 * with {@code k} in {@code [0, +Inf]}). The shift of an unknown value, or by an
 * unknown amount, is unknown, as in LiSA. A strict comparison of integers
 * excludes its bound (e.g., {@code i < 1} gives {@code i <= 0}), while the one
 * of floating point values is assumed as the non-strict one (e.g.,
 * {@code x < 1.0} gives {@code x <= 1.0}, as it holds with {@code x} being
 * {@code 0.5}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustNumericInterval extends Interval {

	/**
	 * The widest amount of a shift whose power of two is computed.
	 */
	private static final int MAX_AMOUNT = 128;

	/**
	 * Builds the interval domain.
	 */
	public RustNumericInterval() {
		super();
	}

	@Override
	public IntInterval evalConstant(
			Constant constant,
			ProgramPoint pp,
			SemanticOracle oracle) {
		if (constant.getValue() instanceof Double value && (value.isInfinite() || value.isNaN()))
			// a literal out of the range of its type is an infinity (e.g.,
			// 1e400, which rustc denies by default), beyond the bounds of the
			// intervals
			return IntInterval.TOP;
		IntInterval value = super.evalConstant(constant, pp, oracle);
		if (isFloatingPoint(constant.getStaticType()))
			// a literal without a suffix might be an f32, whose nearest value
			// to the literal might not be the f64 one (e.g., 16777217.0 is
			// 16777216 as an f32)
			return rounded(value, constant.getStaticType());
		return value;
	}

	@Override
	public IntInterval evalTypeConv(
			BinaryExpression conv,
			IntInterval left,
			IntInterval right,
			ProgramPoint pp,
			SemanticOracle oracle)
			throws SemanticException {
		IntInterval converted = super.evalTypeConv(conv, left, right, pp, oracle);
		if (isFloatingPoint(conv.getStaticType()))
			// a conversion to a floating point type rounds the value (e.g.,
			// 16777217 as f32 is 16777216)
			return rounded(converted, conv.getStaticType());
		return converted;
	}

	@Override
	public IntInterval evalBinaryExpression(
			BinaryExpression expression,
			IntInterval left,
			IntInterval right,
			ProgramPoint pp,
			SemanticOracle oracle)
			throws SemanticException {
		BinaryOperator operator = expression.getOperator();
		Type type = expression.getStaticType();
		boolean numeric = type.isNumericType(), integral = numeric && type.asNumericType().isIntegral();
		if (operator instanceof DivisionOperator && integral)
			return quotient(left, right);
		if (operator instanceof DivisionOperator && numeric && !left.isBottom() && !right.isBottom()
				&& (right.includes(IntInterval.ZERO) || (left.isInfinite() && right.isInfinite())))
			// a floating point value divided by zero is an infinity, whose
			// sign depends on the one of the zero (not modeled), or NaN (0.0 /
			// 0.0, as an infinity divided by another one), which is not
			// modeled
			return IntInterval.TOP;
		if (operator instanceof RemainderOperator && numeric)
			return remainder(left, right, integral);
		// the shift of an unknown value, or by an unknown amount, is unknown
		if ((operator == BitwiseShiftLeft.INSTANCE || operator == BitwiseShiftRight.INSTANCE)
				&& !left.isTop() && !right.isTop())
			return shift(left, right, operator == BitwiseShiftLeft.INSTANCE);
		IntInterval result = super.evalBinaryExpression(expression, left, right, pp, oracle);
		if (isFloatingPoint(type) && (operator instanceof AdditionOperator || operator instanceof SubtractionOperator
				|| operator instanceof MultiplicationOperator || operator instanceof DivisionOperator))
			// the exact result is rounded to a value of the type (e.g., 1e16 +
			// 1.0 is 1e16 with f64), while a remainder is exact
			return rounded(result, type);
		return result;
	}

	/**
	 * Yields whether the given type is a floating point one.
	 */
	private static boolean isFloatingPoint(
			Type type) {
		return type.isNumericType() && !type.asNumericType().isIntegral();
	}

	/**
	 * Yields the given exact values with their bounds rounded outward to values
	 * of the given floating point type, the low one down and the high one up:
	 * to the ones of {@code f64}, or to the ones of {@code f32} if the type
	 * might be {@code f32} (it is, or it is still to be inferred), which are
	 * values of {@code f64} too.
	 */
	private static IntInterval rounded(
			IntInterval exact,
			Type type) {
		if (exact.isBottom() || exact.isTop())
			return exact;
		boolean single = type.asNumericType().getNBits() != 64;
		MathNumber low = exact.getLow(), high = exact.getHigh();
		try {
			return new IntInterval(low.isFinite() ? rounded(low, single, false) : low,
					high.isFinite() ? rounded(high, single, true) : high);
		} catch (MathNumberConversionException e) {
			return IntInterval.TOP;
		}
	}

	/**
	 * Yields the nearest value of {@code f32} ({@code single}) or of
	 * {@code f64} to the given finite bound that is not below it ({@code up})
	 * or not above it: the bound itself if it is a value of the type, and an
	 * infinity if the operation might overflow to it.
	 */
	private static MathNumber rounded(
			MathNumber bound,
			boolean single,
			boolean up)
			throws MathNumberConversionException {
		double value = bound.toDouble();
		if (single)
			value = (float) value;
		if (Double.isInfinite(value)) {
			// beyond the largest value of the type: the result is that value,
			// or an infinity
			double largest = single ? Float.MAX_VALUE : Double.MAX_VALUE;
			if (value > 0)
				return up ? MathNumber.PLUS_INFINITY : new MathNumber(new BigDecimal(largest));
			return up ? new MathNumber(new BigDecimal(-largest)) : MathNumber.MINUS_INFINITY;
		}

		// the nearest value, moved to the next one if it is on the wrong side
		// of the bound (no value of the type lies between the two)
		int order = new BigDecimal(value).compareTo(bound.getNumber());
		if (order == 0)
			return bound;
		if (up && order < 0)
			value = single ? Math.nextUp((float) value) : Math.nextUp(value);
		else if (!up && order > 0)
			value = single ? Math.nextDown((float) value) : Math.nextDown(value);
		if (Double.isInfinite(value))
			return value > 0 ? MathNumber.PLUS_INFINITY : MathNumber.MINUS_INFINITY;
		return new MathNumber(new BigDecimal(value));
	}

	@Override
	public ValueEnvironment<IntInterval> assumeBinaryExpression(
			ValueEnvironment<IntInterval> environment,
			BinaryExpression expression,
			ProgramPoint src,
			ProgramPoint dest,
			SemanticOracle oracle)
			throws SemanticException {
		BinaryOperator operator = expression.getOperator();
		// the operands of a comparison have the same type, so that they are
		// floating point values only if both might be (e.g., n > 1 compares
		// integers even if n is unknown)
		if ((operator == ComparisonLt.INSTANCE || operator == ComparisonGt.INSTANCE)
				&& mayBeFloatingPoint(expression.getLeft(), src, oracle)
				&& mayBeFloatingPoint(expression.getRight(), src, oracle))
			// LiSA refines a strict comparison by one (x < 1 gives x <= 0),
			// which is wrong for floating point values (x < 1.0 holds with x
			// being 0.5): it is assumed as the non-strict one
			expression = new BinaryExpression(expression.getStaticType(), expression.getLeft(),
					expression.getRight(), operator == ComparisonLt.INSTANCE ? ComparisonLe.INSTANCE
							: ComparisonGe.INSTANCE,
					expression.getCodeLocation());
		return super.assumeBinaryExpression(environment, expression, src, dest, oracle);
	}

	/**
	 * Yields whether the value of the given expression might be a floating
	 * point one (an unknown value might be of any type).
	 */
	private static boolean mayBeFloatingPoint(
			SymbolicExpression expression,
			ProgramPoint pp,
			SemanticOracle oracle)
			throws SemanticException {
		if (oracle == null)
			return true;
		for (Type type : oracle.getRuntimeTypesOf(expression, pp))
			if (type.isUntyped() || (type.isNumericType() && !type.asNumericType().isIntegral()))
				return true;
		return false;
	}

	/**
	 * Yields the quotient of the integer division of the given values by the
	 * given divisors, rounded toward zero.
	 */
	private static IntInterval quotient(
			IntInterval value,
			IntInterval divisor) {
		if (value.isBottom() || divisor.isBottom())
			return IntInterval.BOTTOM;

		// the divisors are integers, and zero makes the program panic: the
		// negative divisors and the positive ones are divided apart
		MathNumber from = divisor.getLow().roundUp(), to = divisor.getHigh().roundDown();
		MathNumber[][] signs = { { from, to.min(MathNumber.MINUS_ONE) }, { from.max(MathNumber.ONE), to } };
		boolean divides = false;
		MathNumber low = null, high = null;
		for (MathNumber[] divisors : signs)
			if (divisors[0].compareTo(divisors[1]) <= 0) {
				divides = true;
				// a quotient is monotone in the value and in a divisor of one
				// sign, and so is its rounding toward zero, so that its bounds
				// are the quotients of the bounds
				for (MathNumber x : new MathNumber[] { value.getLow(), value.getHigh() })
					for (MathNumber y : divisors) {
						MathNumber quotient = truncatedQuotient(x, y);
						if (quotient != null) {
							low = low == null ? quotient : low.min(quotient);
							high = high == null ? quotient : high.max(quotient);
						}
					}
			}

		if (!divides)
			return IntInterval.BOTTOM;
		if (low == null)
			return IntInterval.TOP;
		return new IntInterval(low, high);
	}

	/**
	 * Yields the remainder of the division of the given values by the given
	 * divisors, integers or floating point values, which has the sign of the
	 * dividend.
	 */
	private static IntInterval remainder(
			IntInterval value,
			IntInterval divisor,
			boolean integral) {
		if (value.isBottom() || divisor.isBottom())
			return IntInterval.BOTTOM;
		if (!integral && (divisor.includes(IntInterval.ZERO) || value.isInfinite()))
			// the floating point remainder by zero, or of an infinity, is NaN,
			// which is not modeled
			return IntInterval.TOP;

		// the integer divisors are integers, and zero makes the program panic
		MathNumber from = divisor.getLow(), to = divisor.getHigh();
		if (integral) {
			from = from.roundUp();
			to = to.roundDown();
		}
		if (from.compareTo(to) > 0 || (from.isZero() && to.isZero()))
			return IntInterval.BOTTOM;

		MathNumber low = value.getLow(), high = value.getHigh();
		if (integral && from.compareTo(to) == 0 && from.isFinite() && low.isFinite() && high.isFinite()) {
			// the dividends with the same quotient by the divisor are the
			// remainders plus the same multiple of the divisor (e.g., [9, 11]
			// % 4 is [1, 3])
			MathNumber quotient = truncatedQuotient(low, from);
			if (quotient.compareTo(truncatedQuotient(high, from)) == 0) {
				MathNumber multiple = quotient.multiply(from);
				return new IntInterval(low.subtract(multiple), high.subtract(multiple));
			}
		}

		// otherwise, a remainder has the sign of the dividend, it is not
		// larger than the dividend in absolute value, and it is smaller than
		// the divisor in absolute value (e.g., [-9, 6] % 4 is [-3, 3])
		MathNumber largest = from.abs().max(to.abs());
		MathNumber bound = integral ? largest.subtract(MathNumber.ONE) : largest;
		return new IntInterval(low.min(MathNumber.ZERO).max(bound.multiply(MathNumber.MINUS_ONE)),
				high.max(MathNumber.ZERO).min(bound));
	}

	/**
	 * Yields the quotient of the given bounds, rounded toward zero, or
	 * {@code null} if both are infinite (another bound of the divisor, of the
	 * same sign, is finite, and its quotients are the bounds of the ones of the
	 * infinite one).
	 */
	private static MathNumber truncatedQuotient(
			MathNumber value,
			MathNumber divisor) {
		if (value.isInfinite() && divisor.isInfinite())
			return null;
		if (divisor.isInfinite())
			return MathNumber.ZERO;
		if (value.isInfinite())
			return value.isPositive() == divisor.isPositive() ? MathNumber.PLUS_INFINITY : MathNumber.MINUS_INFINITY;
		return new MathNumber(value.getNumber().divide(divisor.getNumber(), 0, RoundingMode.DOWN));
	}

	/**
	 * Yields the shift of the given values by the given amounts, to the left
	 * ({@code x << k}) or to the right ({@code x >> k}).
	 */
	private static IntInterval shift(
			IntInterval value,
			IntInterval amount,
			boolean left) {
		if (value.isBottom() || amount.isBottom() || amount.getHigh().compareTo(MathNumber.ZERO) < 0)
			return IntInterval.BOTTOM;

		// the amounts are integers, the negative ones make the program panic
		MathNumber max = new MathNumber(MAX_AMOUNT);
		MathNumber from = amount.getLow().max(MathNumber.ZERO).roundDown().min(max);
		MathNumber to = amount.getHigh().roundUp();
		boolean beyond = to.compareTo(max) > 0;
		if (beyond)
			to = max;

		// a shift is monotone in the value and in the amount, so that its
		// bounds are the shifts of the bounds
		MathNumber low = null, high = null;
		try {
			for (MathNumber x : new MathNumber[] { value.getLow(), value.getHigh() })
				for (MathNumber k : new MathNumber[] { from, to }) {
					MathNumber power = new MathNumber(new BigDecimal(BigInteger.ONE.shiftLeft(k.toInt())));
					MathNumber shifted = left ? x.multiply(power) : x.divide(power).roundDown();
					low = low == null ? shifted : low.min(shifted);
					high = high == null ? shifted : high.max(shifted);
				}
		} catch (MathNumberConversionException e) {
			return IntInterval.TOP;
		}

		if (beyond)
			// beyond the widest amount, the shifts of a value move towards
			// their limits: x << k towards infinity (with the sign of x), and
			// x >> k towards 0 when x is not negative and -1 otherwise
			if (left) {
				if (value.getLow().compareTo(MathNumber.ZERO) < 0)
					low = MathNumber.MINUS_INFINITY;
				if (value.getHigh().compareTo(MathNumber.ZERO) > 0)
					high = MathNumber.PLUS_INFINITY;
			} else {
				if (value.getHigh().compareTo(MathNumber.ZERO) >= 0)
					low = low.min(MathNumber.ZERO);
				if (value.getLow().compareTo(MathNumber.ZERO) < 0)
					high = high.max(MathNumber.MINUS_ONE);
			}

		return new IntInterval(low, high);
	}
}
