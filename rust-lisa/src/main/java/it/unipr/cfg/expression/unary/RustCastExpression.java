package it.unipr.cfg.expression.unary;

import it.unipr.cfg.type.numeric.floating.RustF32Type;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.cfg.type.primitive.RustPointerType;
import it.unipr.frontend.RustFrontendUtilities;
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
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.PushFromConstraints;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLe;
import it.unive.lisa.symbolic.value.operator.binary.LogicalAnd;
import it.unive.lisa.symbolic.value.operator.binary.TypeCast;
import it.unive.lisa.symbolic.value.operator.binary.TypeConv;
import it.unive.lisa.symbolic.value.operator.unary.LogicalNegation;
import it.unive.lisa.symbolic.value.operator.unary.NumericNegation;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeTokenType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Rust type cast expression (e.g., x as Type). A cast to an integer type keeps
 * the value if the type can represent it, otherwise it wraps an integer (e.g.,
 * {@code 300 as u8} is {@code 44}) and saturates a float (e.g.,
 * {@code 1e10 as i32} is {@code i32::MAX}), after truncating it toward zero
 * (e.g., {@code 3.7 as i32} is {@code 3}). The result of the cast of a constant
 * is computed exactly, while the one of a value that the type cannot represent
 * is any value of the type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustCastExpression extends UnaryExpression {

	/**
	 * Builds the cast expression.
	 *
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param type     the type to cast to
	 * @param expr     the expression to apply the cast
	 */
	public RustCastExpression(CFG cfg, CodeLocation location, Type type, Expression expr) {
		super(cfg, location, "as", type, expr);
	}

	@Override
	public String toString() {
		return getSubExpression() + " as " + getStaticType();
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		Type target = getStaticType();
		CodeLocation location = getLocation();

		if (target instanceof RustPointerType)
			// casting to a raw pointer (e.g., &x as *const i32) keeps the
			// address: LiSA's type cast would instead filter out the runtime
			// types of references, which are not raw pointers
			return analysis.smallStepSemantics(state, expr, this);

		Constant token = new Constant(new TypeTokenType(Collections.singleton(target)), target, location);
		if (!target.isNumericType() && !target.isCharacterType())
			// e.g., a cast between references: the value is kept, if its
			// type can be cast to the target
			return analysis.smallStepSemantics(state,
					new BinaryExpression(target, expr, token, TypeCast.INSTANCE, location), this);

		// a number, a boolean or a character is converted to the target
		BinaryExpression converted = new BinaryExpression(target, expr, token, TypeConv.INSTANCE, location);
		if (!target.isNumericType() || !target.asNumericType().isIntegral())
			// a float or a character keeps the value
			return analysis.smallStepSemantics(state, converted, this);

		NumericType integral = target.asNumericType();
		BigInteger min = min(integral), max = max(integral);

		Object constant = constantValue(expr);
		if (constant != null) {
			Number value = cast(constant, integral);
			if (value != null)
				return analysis.smallStepSemantics(state, new Constant(target, value, location), this);
		}

		Type bool = RustBooleanType.getInstance();
		SymbolicExpression fits = new BinaryExpression(bool,
				new BinaryExpression(bool, new Constant(target, narrow(min), location), expr, ComparisonLe.INSTANCE,
						location),
				new BinaryExpression(bool, expr, new Constant(target, narrow(max), location), ComparisonLe.INSTANCE,
						location),
				LogicalAnd.INSTANCE, location);

		// the value is kept if the type can represent it
		AnalysisState<A> result = state.bottomExecution();
		AnalysisState<A> kept = analysis.assume(state, fits, this, this);
		if (!kept.getExecutionState().isBottom())
			result = result.lub(analysis.smallStepSemantics(kept, converted, this));

		// otherwise, it is wrapped or saturated: any value of the type
		AnalysisState<A> other = analysis.assume(state,
				new it.unive.lisa.symbolic.value.UnaryExpression(bool, fits, LogicalNegation.INSTANCE, location), this,
				this);
		if (!other.getExecutionState().isBottom()) {
			PushAny any = new PushAny(target, location);
			Set<BinaryExpression> bounds = new HashSet<>();
			// the bounds that do not fit an int are left open
			if (narrow(min) instanceof Integer)
				bounds.add(new BinaryExpression(bool, new Constant(target, narrow(min), location), any,
						ComparisonLe.INSTANCE, location));
			if (narrow(max) instanceof Integer)
				bounds.add(new BinaryExpression(bool, new Constant(target, narrow(max), location), any,
						ComparisonGe.INSTANCE, location));
			result = result.lub(
					analysis.smallStepSemantics(other, new PushFromConstraints(target, location, bounds), this));
		}

		return result;
	}

	/**
	 * Yields the value of the given expression if it is a constant, or the
	 * opposite of a numeric constant (e.g., {@code -1}). The value of a float
	 * literal without a suffix, which is exact, is the nearest one of its type,
	 * {@code f64} if it is not inferred, as the cast does not constrain it
	 * (e.g., {@code 16777217.0 as i32} is {@code 16777217}).
	 * 
	 * @param expr the expression
	 * 
	 * @return the value of {@code expr}, or {@code null} if it is not a
	 *             constant
	 */
	private static Object constantValue(SymbolicExpression expr) {
		if (expr instanceof Constant)
			return nearest((Constant) expr);

		if (expr instanceof it.unive.lisa.symbolic.value.UnaryExpression
				&& ((it.unive.lisa.symbolic.value.UnaryExpression) expr).getOperator() == NumericNegation.INSTANCE
				&& ((it.unive.lisa.symbolic.value.UnaryExpression) expr).getExpression() instanceof Constant) {
			Object value = nearest((Constant) ((it.unive.lisa.symbolic.value.UnaryExpression) expr).getExpression());
			if (value instanceof Double)
				return -(Double) value;
			if (value instanceof Integer || value instanceof Long || value instanceof BigInteger)
				return new BigInteger(value.toString()).negate();
		}

		return null;
	}

	/**
	 * Yields the value of the given constant, where the exact value of a float
	 * literal without a suffix is the nearest one of its type.
	 */
	private static Object nearest(Constant constant) {
		if (constant.getValue() instanceof BigDecimal exact)
			return RustFrontendUtilities.nearest(exact, constant.getStaticType() instanceof RustF32Type);
		return constant.getValue();
	}

	/**
	 * Yields the value of the cast of a constant to an integer type: an integer
	 * wraps (two's complement), a float is truncated toward zero and saturates
	 * ({@code NaN} is {@code 0}), and a boolean is {@code 0} or {@code 1}.
	 *
	 * @param value the value of the constant
	 * @param type  the integer type
	 *
	 * @return the value of the cast, or {@code null} if {@code value} is not a
	 *             number nor a boolean
	 */
	private static Number cast(Object value, NumericType type) {
		BigInteger min = min(type), max = max(type);
		if (value instanceof Double) {
			double d = (Double) value;
			if (Double.isNaN(d))
				return 0;
			if (Double.isInfinite(d))
				return narrow(d > 0 ? max : min);
			BigInteger truncated = new BigDecimal(d).toBigInteger();
			return narrow(truncated.max(min).min(max));
		}

		BigInteger integer;
		if (value instanceof Boolean)
			integer = (Boolean) value ? BigInteger.ONE : BigInteger.ZERO;
		else if (value instanceof Integer || value instanceof Long || value instanceof BigInteger)
			integer = new BigInteger(value.toString());
		else
			return null;

		BigInteger size = BigInteger.ONE.shiftLeft(type.getNBits());
		return narrow(integer.subtract(min).mod(size).add(min));
	}

	private static BigInteger min(NumericType type) {
		return type.isUnsigned() ? BigInteger.ZERO : BigInteger.ONE.shiftLeft(type.getNBits() - 1).negate();
	}

	private static BigInteger max(NumericType type) {
		return BigInteger.ONE.shiftLeft(type.isUnsigned() ? type.getNBits() : type.getNBits() - 1)
				.subtract(BigInteger.ONE);
	}

	/**
	 * Yields the given integer as an {@link Integer} if it fits, else as a
	 * {@link Long} if it fits, else as it is (as integer literals do).
	 */
	private static Number narrow(BigInteger value) {
		if (value.bitLength() < Integer.SIZE)
			return value.intValue();
		if (value.bitLength() < Long.SIZE)
			return value.longValue();
		return value;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
