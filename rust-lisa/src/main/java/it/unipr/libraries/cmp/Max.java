package it.unipr.libraries.cmp;

import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.symbolic.value.operator.binary.BinaryOperator;
import it.unive.lisa.symbolic.value.operator.binary.NumericMax;

/**
 * The greatest of two values, {@code std::cmp::max(v1, v2)}, or
 * {@code v1.max(v2)} (see {@link Extremum}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Max extends Extremum {

	/**
	 * Builds the expression.
	 *
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location where this expression is defined
	 * @param left     the first value
	 * @param right    the second value
	 */
	public Max(CFG cfg, CodeLocation location, Expression left, Expression right) {
		super(cfg, location, "max", left, right);
	}

	/**
	 * Builds the expression standing for a call to the function.
	 *
	 * @param cfg      the cfg of the call
	 * @param location the location of the call
	 * @param params   the parameters of the call
	 *
	 * @return the expression
	 */
	public static Max build(CFG cfg, CodeLocation location, Expression[] params) {
		return new Max(cfg, location, params[0], params[1]);
	}

	@Override
	protected BinaryOperator operator() {
		return NumericMax.INSTANCE;
	}
}
