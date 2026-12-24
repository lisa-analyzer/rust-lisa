package it.unipr.analysis.value;

import it.unipr.cfg.type.numeric.floating.RustF32Type;
import it.unipr.cfg.type.numeric.floating.RustF64Type;
import it.unipr.frontend.RustFrontendUtilities;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.SemanticOracle;
import it.unive.lisa.analysis.nonrelational.value.ValueEnvironment;
import it.unive.lisa.analysis.numeric.Interval;
import it.unive.lisa.program.cfg.ProgramPoint;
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
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGt;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLt;
import it.unive.lisa.symbolic.value.operator.unary.NumericNegation;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeTokenType;
import it.unive.lisa.util.numeric.IntInterval;
import it.unive.lisa.util.numeric.MathNumber;
import it.unive.lisa.util.numeric.MathNumberConversionException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * The interval domain of LiSA, where the integer divisions, their remainders
 * and the shifts of integers are the ones of Rust, and the integers beyond the
 * range of {@code long} (e.g., {@code u64::MAX}), which LiSA does not evaluate,
 * are evaluated too. An integer division is rounded toward zero (e.g.,
 * {@code 7 / 2} is {@code 3} and {@code -7 / 2} is {@code -3}), and its
 * remainder has the sign of the dividend (e.g., {@code 7 % 2} is {@code 1} and
 * {@code -7 % 2} is {@code -1}), where the remainders by up to
 * {@value #MAX_DIVISORS} integer divisors are computed one by one (e.g.,
 * {@code 7 % k} is in {@code [0, 3]} with {@code k} in {@code [1, 5]}), and a
 * divisor above the dividend keeps it (e.g., {@code x % k} is {@code x} with
 * {@code x} in {@code [3, 5]} and {@code k} in {@code [10, 20]}). An integer
 * division by zero makes the program panic, so only the executions with the
 * other divisors go on (e.g., {@code 7 / k} is in {@code [1, 7]} with {@code k}
 * in {@code [0, 5]}, and the division of a value by {@code 0} is bottom). The
 * floating point values are exact, while LiSA rounds their bounds to integers
 * (e.g., {@code 0.5} is in {@code [0, 1]} in LiSA), and so are their sums,
 * their differences, and the products and the quotients of single values (e.g.,
 * {@code 0.1 * 3.0}), while the other products and quotients are the ones of
 * LiSA. A floating point remainder is exact when the dividends have the same
 * quotient by the divisor, rounded toward zero (e.g., {@code 7.5 % 2.0} is
 * {@code 1.5}), and so is the one by divisors above the dividend, while
 * otherwise it is bounded by the dividend and the divisor as the integer one,
 * without being an integer (e.g., {@code x % 2.0} is in {@code [0, 2]} with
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
 * {@code f64}, and {@code 16777217 as f32} is in {@code [16777216, 16777218]}).
 * A literal is the nearest value of its type, and a literal without a suffix
 * whose type is not inferred is between its nearest values of {@code f32} and
 * of {@code f64} (e.g., {@code 16777217.0} is in {@code [16777216, 16777217]}
 * in {@code let x = 16777217.0;}, while it is {@code 16777216} in
 * {@code let x: f32 = 16777217.0;} and {@code 16777217} in
 * {@code let x: f64 = 16777217.0;}, see
 * {@link it.unipr.cfg.RustTyper#typeLiterals}). A conversion to an integer type
 * rounds the value toward zero (e.g., {@code 2.5 as i32} is {@code 2}, and
 * {@code -2.5 as i32} is {@code -2}). The bitwise and, or and xor of integers
 * are the ones of two's complement, exact on single values (e.g.,
 * {@code 0xF0 | 0x0F} is {@code 255}) and bounded otherwise (e.g.,
 * {@code x & 0xFF} is in {@code [0, 255]} with any {@code x}), while the bounds
 * of LiSA might exclude some of them (e.g., {@code -2 & -3} is {@code -4},
 * below both). Of the shifts, {@code x << k} is {@code x * 2^k}, and
 * {@code x >> k} is {@code x / 2^k} rounded down (an arithmetic shift, e.g.,
 * {@code 5 >> 1} is {@code 2} and {@code -5 >> 1} is {@code -3}). A negative
 * amount makes the program panic (in debug builds), so only the executions with
 * the other amounts go on, and the shift of a value by amounts that are all
 * negative is bottom. As integer overflows are not modeled (integers are
 * unbounded), an amount is not bounded by the number of bits of the shifted
 * integer: the powers of two are computed up to the amount {@value #MAX_AMOUNT}
 * (the bits of the widest Rust integers), and beyond it a value is bounded by
 * the limits of its shifts (e.g., {@code 5 >> k} is {@code 0} with {@code k} in
 * {@code [200, 300]}, and it is in {@code [0, 5]} with {@code k} in
 * {@code [0, +Inf]}). The shift of an unknown value, or by an unknown amount,
 * is unknown, as in LiSA. A strict comparison of integers excludes its bound
 * (e.g., {@code i < 1} gives {@code i <= 0}), while the one of floating point
 * values, which holds with values between the integers (e.g., {@code x < 1.0}
 * holds with {@code x} being {@code 0.5}), is assumed as the non-strict one,
 * where a literal of {@code f32} or of {@code f64} is moved to the next value
 * of its type (e.g., {@code x < 1.0} gives {@code x <= 0.9999999999999999} with
 * {@code f64}, and {@code x <= 1.0} with the literal {@code 1.0} whose type is
 * not inferred).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustNumericInterval extends Interval {

	/**
	 * The widest amount of a shift whose power of two is computed.
	 */
	private static final int MAX_AMOUNT = 128;

	/**
	 * The most integer divisors whose remainders are computed one by one.
	 */
	private static final int MAX_DIVISORS = 1000;

	/**
	 * The digits of the bounds of a quotient of floating point values, far more
	 * than the ones that tell the values of {@code f64} apart.
	 */
	private static final MathContext LOW_QUOTIENT = new MathContext(40, RoundingMode.FLOOR),
			HIGH_QUOTIENT = new MathContext(40, RoundingMode.CEILING);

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
		if (constant.getValue() instanceof BigDecimal literal)
			// a literal without a suffix, whose value is exact
			return nearest(literal, constant.getStaticType());
		IntInterval value;
		if (constant.getValue() instanceof Double number) {
			if (number.isInfinite() || number.isNaN())
				// a literal out of the range of its type is an infinity (e.g.,
				// 1e400, which rustc denies by default), beyond the bounds of
				// the intervals
				return IntInterval.TOP;
			// the exact value of the literal, which LiSA rounds to integers
			// (e.g., 0.5)
			MathNumber exact = new MathNumber(new BigDecimal(number));
			value = new IntInterval(exact, exact);
		} else if (constant.getValue() instanceof BigInteger integer) {
			// an integer beyond the range of long (e.g., u64::MAX), which LiSA
			// does not evaluate
			MathNumber exact = new MathNumber(new BigDecimal(integer));
			value = new IntInterval(exact, exact);
		} else
			value = super.evalConstant(constant, pp, oracle);
		if (isFloatingPoint(constant.getStaticType()))
			// a value whose type might be f32 (e.g., a pattern) is rounded to
			// its values
			return rounded(value, constant.getStaticType());
		return value;
	}

	/**
	 * Yields the nearest value of the given type to the given literal without a
	 * suffix: the one of {@code f32} or of {@code f64}, and either one if the
	 * type is still to be inferred (e.g., {@code 16777217.0} is in
	 * {@code [16777216, 16777217]}, as it is {@code 16777216} as an
	 * {@code f32}).
	 */
	private static IntInterval nearest(
			BigDecimal literal,
			Type type) {
		double f64 = RustFrontendUtilities.nearest(literal, false), f32 = RustFrontendUtilities.nearest(literal, true);
		if (Double.isInfinite(f64) || (type instanceof RustF32Type && Double.isInfinite(f32)))
			// beyond the range of its type, the literal is an infinity
			// (denied by default), beyond the bounds of the intervals
			return IntInterval.TOP;
		MathNumber wide = new MathNumber(new BigDecimal(f64));
		if (type instanceof RustF64Type)
			return new IntInterval(wide, wide);
		MathNumber single = Double.isInfinite(f32) ? (f32 > 0 ? MathNumber.PLUS_INFINITY : MathNumber.MINUS_INFINITY)
				: new MathNumber(new BigDecimal(f32));
		if (type instanceof RustF32Type)
			return new IntInterval(single, single);
		return new IntInterval(wide.min(single), wide.max(single));
	}

	@Override
	public IntInterval evalUnaryExpression(
			UnaryExpression expression,
			IntInterval arg,
			ProgramPoint pp,
			SemanticOracle oracle)
			throws SemanticException {
		if (expression.getOperator() == NumericNegation.INSTANCE && !arg.isBottom() && !arg.isTop())
			// exact, while LiSA rounds the bounds to integers (e.g., -0.5)
			return new IntInterval(arg.getHigh().multiply(MathNumber.MINUS_ONE),
					arg.getLow().multiply(MathNumber.MINUS_ONE));
		return super.evalUnaryExpression(expression, arg, pp, oracle);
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
		// the type of the value is the one of the token
		Type target = conv.getStaticType();
		if (conv.getRight().getStaticType() instanceof TypeTokenType token && token.getTypes().size() == 1)
			target = token.getTypes().iterator().next();
		if (isFloatingPoint(target))
			// a conversion to a floating point type rounds the value (e.g.,
			// 16777217 as f32 is 16777216)
			return rounded(converted, target);
		if (target.isNumericType() && !converted.isBottom() && !converted.isTop())
			// a conversion to an integer type truncates the value toward zero
			// (e.g., 2.5 as i32 is 2, and -2.5 as i32 is -2)
			return new IntInterval(truncated(converted.getLow()), truncated(converted.getHigh()));
		return converted;
	}

	/**
	 * Yields the given bound rounded toward zero.
	 */
	private static MathNumber truncated(
			MathNumber bound) {
		if (!bound.isFinite() || bound.getNumber().scale() <= 0)
			return bound;
		return new MathNumber(bound.getNumber().setScale(0, RoundingMode.DOWN));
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
		if (operator == BitwiseAnd.INSTANCE || operator == BitwiseOr.INSTANCE || operator == BitwiseXor.INSTANCE)
			return bitwise(left, right, operator);
		// the shift of an unknown value, or by an unknown amount, is unknown
		if ((operator == BitwiseShiftLeft.INSTANCE || operator == BitwiseShiftRight.INSTANCE)
				&& !left.isTop() && !right.isTop())
			return shift(left, right, operator == BitwiseShiftLeft.INSTANCE);
		if (isFloatingPoint(type) && (operator instanceof AdditionOperator || operator instanceof SubtractionOperator
				|| operator instanceof MultiplicationOperator || operator instanceof DivisionOperator))
			// the exact result is rounded to a value of the type (e.g., 1e16 +
			// 1.0 is 1e16 with f64), while a remainder is exact
			return rounded(exact(expression, left, right, pp, oracle), type);
		return super.evalBinaryExpression(expression, left, right, pp, oracle);
	}

	/**
	 * Yields the exact sums, differences, products or quotients of the given
	 * floating point values: the sums and the differences of all of them, and
	 * the products and the quotients of single values (e.g., {@code 0.1 *
	 * 3.0}), while the other products and quotients have their bounds rounded
	 * outward to integers, as in LiSA, which lets loops converge. A quotient is
	 * rounded outward when it has more digits than the bounds hold (e.g.,
	 * {@code 1.0 / 3.0}).
	 */
	private IntInterval exact(
			BinaryExpression expression,
			IntInterval left,
			IntInterval right,
			ProgramPoint pp,
			SemanticOracle oracle)
			throws SemanticException {
		if (left.isBottom() || right.isBottom())
			return IntInterval.BOTTOM;
		if (left.isTop() || right.isTop())
			return IntInterval.TOP;
		BinaryOperator operator = expression.getOperator();
		MathNumber low, high;
		if (operator instanceof AdditionOperator) {
			low = left.getLow().add(right.getLow());
			high = left.getHigh().add(right.getHigh());
		} else if (operator instanceof SubtractionOperator) {
			low = left.getLow().subtract(right.getHigh());
			high = left.getHigh().subtract(right.getLow());
		} else if (left.isSingleton() && right.isSingleton() && left.getLow().isFinite()
				&& right.getLow().isFinite()) {
			BigDecimal x = left.getLow().getNumber(), y = right.getLow().getNumber();
			if (operator instanceof MultiplicationOperator)
				low = high = new MathNumber(x.multiply(y));
			else {
				// the divisor is not zero (see evalBinaryExpression)
				low = new MathNumber(x.divide(y, LOW_QUOTIENT));
				high = new MathNumber(x.divide(y, HIGH_QUOTIENT));
			}
		} else
			return super.evalBinaryExpression(expression, left, right, pp, oracle);
		if (low.isNaN() || high.isNaN())
			return IntInterval.TOP;
		return new IntInterval(low, high);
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
				&& mayBeFloatingPoint(expression.getRight(), src, oracle)) {
			// LiSA refines a strict comparison by one (x < 1 gives x <= 0),
			// which is wrong for floating point values (x < 1.0 holds with x
			// being 0.5): it is assumed as the non-strict one, with a literal
			// moved to the next value of its type (x < c gives x <= c', with
			// c' the largest value below c, and c < x gives c'' <= x, with c''
			// the smallest value above c)
			boolean lt = operator == ComparisonLt.INSTANCE;
			expression = new BinaryExpression(expression.getStaticType(),
					next(expression.getLeft(), lt, src, oracle), next(expression.getRight(), !lt, src, oracle),
					lt ? ComparisonLe.INSTANCE : ComparisonGe.INSTANCE, expression.getCodeLocation());
		}
		return super.assumeBinaryExpression(environment, expression, src, dest, oracle);
	}

	/**
	 * Yields the next value above ({@code up}) or below the given operand of a
	 * strict comparison, if it is a floating point literal of {@code f32} or of
	 * {@code f64} (e.g., {@code 0.5} gives {@code 0.49999999999999994} below it
	 * with {@code f64}), and the operand otherwise (a literal whose type is
	 * still to be inferred is not moved).
	 */
	private SymbolicExpression next(
			SymbolicExpression operand,
			boolean up,
			ProgramPoint pp,
			SemanticOracle oracle) {
		if (!(operand instanceof Constant constant)
				|| !(constant.getValue() instanceof Double || constant.getValue() instanceof BigDecimal))
			return operand;
		boolean single = constant.getStaticType() instanceof RustF32Type;
		if (!single && !(constant.getStaticType() instanceof RustF64Type))
			return operand;
		IntInterval value = evalConstant(constant, pp, oracle);
		if (value.isBottom() || value.isTop())
			return operand;
		try {
			// the bounds of the literal are values of its type: the next value
			// is the one above the low bound or below the high one
			double bound = (up ? value.getLow() : value.getHigh()).toDouble();
			double next = single ? (up ? Math.nextUp((float) bound) : Math.nextDown((float) bound))
					: up ? Math.nextUp(bound) : Math.nextDown(bound);
			return new Constant(constant.getStaticType(), next, constant.getCodeLocation());
		} catch (MathNumberConversionException e) {
			return operand;
		}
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
	 * dividend and does not depend on the one of the divisor: it is the
	 * remainder of the absolute values, with the sign of the dividend (e.g.,
	 * {@code -7 % -2} is {@code -(7 % 2)}).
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

		// the absolute values of the divisors other than zero (the ones of
		// the negative divisors and of the positive ones, which include 1 if
		// both are there)
		MathNumber smallest, largest = from.abs().max(to.abs());
		if (from.compareTo(MathNumber.ZERO) > 0)
			smallest = from;
		else if (to.compareTo(MathNumber.ZERO) < 0)
			smallest = to.abs();
		else
			smallest = MathNumber.ONE;

		// the dividends that are not negative, and the opposite ones of the
		// negative dividends (the integer ones are not above -1)
		MathNumber low = value.getLow(), high = value.getHigh();
		IntInterval result = IntInterval.BOTTOM;
		if (high.compareTo(MathNumber.ZERO) >= 0)
			result = hull(result, remainder(low.max(MathNumber.ZERO), high, smallest, largest, integral));
		MathNumber nearest = high.multiply(MathNumber.MINUS_ONE).max(integral ? MathNumber.ONE : MathNumber.ZERO),
				farthest = low.multiply(MathNumber.MINUS_ONE);
		if (low.compareTo(MathNumber.ZERO) < 0 && nearest.compareTo(farthest) <= 0) {
			IntInterval opposite = remainder(nearest, farthest, smallest, largest, integral);
			if (!opposite.isBottom())
				result = hull(result, new IntInterval(opposite.getHigh().multiply(MathNumber.MINUS_ONE),
						opposite.getLow().multiply(MathNumber.MINUS_ONE)));
		}
		return result;
	}

	/**
	 * Yields the remainder of the division of the dividends from {@code low} to
	 * {@code high}, which are not negative, by the divisors from
	 * {@code smallest} to {@code largest}, which are positive. A divisor above
	 * every dividend keeps them (e.g., {@code [3, 5] % 10} is {@code [3, 5]}).
	 * The others are taken one by one, if they are at most
	 * {@value #MAX_DIVISORS} integers or a single value: the dividends with the
	 * same quotient by a divisor, rounded toward zero, are the remainders plus
	 * the same multiple of the divisor (e.g., {@code [9, 11] % 4} is
	 * {@code [1, 3]}, and {@code 7.5 % 2.0} is {@code 1.5}, as the floating
	 * point remainders are exact), while the remainders of the others go from
	 * {@code 0} to the divisor (excluded), so that, for instance, {@code 7 % k}
	 * is in {@code [0, 3]} with {@code k} in {@code [1, 5]}. Otherwise, a
	 * remainder is smaller than the divisor, and not larger than the dividend
	 * (e.g., {@code x % k} is in {@code [0, 4999]} with {@code k} in
	 * {@code [1, 5000]} and {@code x} in {@code [0, 10000]}).
	 */
	private static IntInterval remainder(
			MathNumber low,
			MathNumber high,
			MathNumber smallest,
			MathNumber largest,
			boolean integral) {
		IntInterval result = IntInterval.BOTTOM;
		if (largest.compareTo(high) > 0)
			result = new IntInterval(low, high);

		// the divisors that are not above every dividend
		MathNumber to = largest.min(high);
		if (smallest.compareTo(to) > 0)
			return result;
		boolean single = smallest.compareTo(to) == 0;
		if (low.isFinite() && to.isFinite() && (single
				|| (integral && to.subtract(smallest).compareTo(new MathNumber(MAX_DIVISORS)) < 0))) {
			for (MathNumber d = smallest; d.compareTo(to) <= 0; d = d.add(MathNumber.ONE)) {
				MathNumber quotient = truncatedQuotient(low, d);
				if (quotient.compareTo(truncatedQuotient(high, d)) == 0) {
					MathNumber multiple = quotient.multiply(d);
					result = hull(result, new IntInterval(low.subtract(multiple), high.subtract(multiple)));
				} else
					result = hull(result, new IntInterval(MathNumber.ZERO, integral ? d.subtract(MathNumber.ONE) : d));
				if (single)
					break;
			}
			return result;
		}
		return hull(result, new IntInterval(MathNumber.ZERO, integral ? to.subtract(MathNumber.ONE) : to));
	}

	/**
	 * Yields the smallest interval containing the given ones.
	 */
	private static IntInterval hull(
			IntInterval first,
			IntInterval second) {
		if (first.isBottom())
			return second;
		if (second.isBottom())
			return first;
		return new IntInterval(first.getLow().min(second.getLow()), first.getHigh().max(second.getHigh()));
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
	 * Yields the bitwise and, or or xor of the given integers, in two's
	 * complement: the exact one of single values (e.g., {@code 0xF0 | 0x0F} is
	 * {@code 255}, and {@code -2 & -3} is {@code -4}), and otherwise the one of
	 * the negative values and of the ones that are not negative, apart, where
	 * the and of values that are not negative is not above any of them, their
	 * or is not below any of them, and their or and their xor are below the
	 * next power of two of the largest one (e.g., {@code x & 0xFF} is in
	 * {@code [0, 255]} with any {@code x}, and {@code x | 1} is in
	 * {@code [1, 15]} with {@code x} in {@code [0, 10]}). The negative values
	 * are the complements ({@code !y}, that is, {@code -y - 1}) of values that
	 * are not negative (e.g., {@code x & y} is {@code !(!x | !y)} with both
	 * negative).
	 */
	private static IntInterval bitwise(
			IntInterval left,
			IntInterval right,
			BinaryOperator operator) {
		if (left.isBottom() || right.isBottom())
			return IntInterval.BOTTOM;
		MathNumber[] x = { left.getLow().roundDown(), left.getHigh().roundUp() },
				y = { right.getLow().roundDown(), right.getHigh().roundUp() };
		if (x[0].isFinite() && y[0].isFinite() && x[0].equals(x[1]) && y[0].equals(y[1])) {
			BigInteger a = x[0].getNumber().toBigInteger(), b = y[0].getNumber().toBigInteger();
			BigInteger result = operator == BitwiseAnd.INSTANCE ? a.and(b)
					: operator == BitwiseOr.INSTANCE ? a.or(b) : a.xor(b);
			MathNumber exact = new MathNumber(new BigDecimal(result));
			return new IntInterval(exact, exact);
		}

		IntInterval result = IntInterval.BOTTOM;
		for (MathNumber[] a : signs(x))
			for (MathNumber[] b : signs(y)) {
				boolean negativeA = a[1].compareTo(MathNumber.ZERO) < 0,
						negativeB = b[1].compareTo(MathNumber.ZERO) < 0;
				IntInterval part;
				if (!negativeA && !negativeB)
					part = notNegative(a, b, operator);
				else if (negativeA && negativeB)
					// x ^ y is !x ^ !y, x & y is !(!x | !y), and x | y is !(!x
					// & !y)
					part = operator == BitwiseXor.INSTANCE
							? notNegative(complement(a), complement(b), operator)
							: complement(notNegative(complement(a), complement(b),
									operator == BitwiseAnd.INSTANCE ? BitwiseOr.INSTANCE : BitwiseAnd.INSTANCE));
				else {
					MathNumber[] negative = negativeA ? a : b, other = negativeA ? b : a;
					if (operator == BitwiseAnd.INSTANCE)
						// some of the bits of the one that is not negative
						part = new IntInterval(MathNumber.ZERO, other[1]);
					else if (operator == BitwiseOr.INSTANCE)
						// some bits set in the negative one
						part = new IntInterval(negative[0], MathNumber.MINUS_ONE);
					else
						// x ^ y is !(!x ^ y)
						part = complement(notNegative(complement(negative), other, operator));
				}
				result = hull(result, part);
			}
		return result;
	}

	/**
	 * Yields the bounds of the negative values and the ones of the values that
	 * are not negative, of the given bounds.
	 */
	private static List<MathNumber[]> signs(
			MathNumber[] bounds) {
		List<MathNumber[]> parts = new ArrayList<>();
		if (bounds[0].compareTo(MathNumber.ZERO) < 0)
			parts.add(new MathNumber[] { bounds[0], bounds[1].min(MathNumber.MINUS_ONE) });
		if (bounds[1].compareTo(MathNumber.ZERO) >= 0)
			parts.add(new MathNumber[] { bounds[0].max(MathNumber.ZERO), bounds[1] });
		return parts;
	}

	/**
	 * Yields the bitwise and, or or xor of the given integers, that are not
	 * negative.
	 */
	private static IntInterval notNegative(
			MathNumber[] x,
			MathNumber[] y,
			BinaryOperator operator) {
		if (operator == BitwiseAnd.INSTANCE)
			return new IntInterval(MathNumber.ZERO, x[1].min(y[1]));
		// below the next power of two of the largest value
		MathNumber largest = x[1].max(y[1]);
		MathNumber bound = largest.isInfinite() ? MathNumber.PLUS_INFINITY
				: new MathNumber(new BigDecimal(BigInteger.ONE
						.shiftLeft(largest.getNumber().toBigInteger().bitLength()).subtract(BigInteger.ONE)));
		if (operator == BitwiseOr.INSTANCE)
			return new IntInterval(x[0].max(y[0]), bound);
		return new IntInterval(MathNumber.ZERO, bound);
	}

	/**
	 * Yields the bounds of the complements ({@code !x}, that is,
	 * {@code -x - 1}) of the integers between the given bounds.
	 */
	private static MathNumber[] complement(
			MathNumber[] bounds) {
		return new MathNumber[] { bounds[1].multiply(MathNumber.MINUS_ONE).subtract(MathNumber.ONE),
				bounds[0].multiply(MathNumber.MINUS_ONE).subtract(MathNumber.ONE) };
	}

	/**
	 * Yields the complements ({@code !x}, that is, {@code -x - 1}) of the
	 * integers of the given interval.
	 */
	private static IntInterval complement(
			IntInterval value) {
		MathNumber[] bounds = complement(new MathNumber[] { value.getLow(), value.getHigh() });
		return new IntInterval(bounds[0], bounds[1]);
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
