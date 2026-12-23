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
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.PluggableStatement;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.operator.binary.NumericNonOverflowingMul;
import it.unive.lisa.type.Type;
import java.math.BigInteger;

/**
 * The power of an integer, {@code x.pow(exp)} (or {@code i32::pow(x, exp)}),
 * where the exponent is a {@code u32}, of the type of the base, also through
 * references to the base (e.g., {@code r.pow(2)}, with {@code r: &i32}, see
 * {@link AutoDeref}). When the exponent is a constant (e.g., {@code x.pow(2)}),
 * the power is the product of that many copies of the base ({@code x * x}), as
 * precise as the multiplication of the domain is (e.g., the one of intervals,
 * that does not know that the two factors are the same value). When it is not,
 * the power is an unknown value of the type of the base. As for the other
 * integer operations, the overflow is not modeled: the integers are unbounded.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Pow extends BinaryExpression implements PluggableStatement {

	/**
	 * The greatest constant exponent whose power is written as a product (a
	 * bound to the size of the product).
	 */
	public static final int MAX_EXPANDED_EXPONENT = 64;

	private Statement originating;

	/**
	 * Builds the expression.
	 *
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location where this expression is defined
	 * @param base     the base
	 * @param exponent the exponent
	 */
	public Pow(CFG cfg, CodeLocation location, Expression base, Expression exponent) {
		super(cfg, location, "pow", AutoDeref.numericType(base.getStaticType()), base, exponent);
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
	public static Pow build(CFG cfg, CodeLocation location, Expression[] params) {
		return new Pow(cfg, location, params[0], params[1]);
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
		Integer exponent = constantExponent(right);
		AnalysisState<A> bases = AutoDeref.values(analysis, state, left, this);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression base : bases.getExecutionExpressions())
			for (Type type : analysis.getRuntimeTypesOf(bases, base, this)) {
				SymbolicExpression power;
				if (!type.isNumericType())
					// not an integer: an unknown value
					power = new PushAny(getStaticType(), getLocation());
				else if (exponent == null)
					// LiSA's power has the common type of the base and of the
					// exponent (u32), not the one of the base, and it is not
					// evaluated by the domain of intervals
					power = new PushAny(type, getLocation());
				else if (exponent == 0)
					power = new Constant(type, 1, getLocation());
				else {
					power = base;
					for (int i = 1; i < exponent; i++)
						power = new it.unive.lisa.symbolic.value.BinaryExpression(type, power, base,
								NumericNonOverflowingMul.INSTANCE, getLocation());
				}
				result = result.lub(analysis.smallStepSemantics(bases, power, this));
			}
		return result;
	}

	/**
	 * Yields the value of the given exponent, if it is a constant between 0 and
	 * {@link #MAX_EXPANDED_EXPONENT}, or {@code null} otherwise.
	 */
	private static Integer constantExponent(SymbolicExpression exponent) {
		if (!(exponent instanceof Constant))
			return null;
		Object value = ((Constant) exponent).getValue();
		BigInteger n;
		if (value instanceof Integer || value instanceof Long)
			n = BigInteger.valueOf(((Number) value).longValue());
		else if (value instanceof BigInteger)
			n = (BigInteger) value;
		else
			return null;
		if (n.signum() < 0 || n.compareTo(BigInteger.valueOf(MAX_EXPANDED_EXPONENT)) > 0)
			return null;
		return n.intValue();
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
