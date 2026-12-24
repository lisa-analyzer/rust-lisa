package it.unipr.cfg.pattern;

import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLt;
import java.util.List;

/**
 * A range pattern (e.g., {@code 1..=5}, or {@code 1...5} in the old syntax, or
 * {@code 1..5}), matching the values between its bounds, or one with no start
 * (e.g., {@code ..=5} or {@code ..5}), matching the values up to its end, or
 * with no end (e.g., {@code 1..}), matching the values from its start.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustRangePattern extends RustPattern {

	private final RustLiteralPattern low;

	private final RustLiteralPattern high;

	private final String operator;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 * @param low      the lower bound, or {@code null} if the range has no
	 *                     start
	 * @param high     the upper bound, or {@code null} if the range has no end
	 * @param operator the operator of the range, that is, {@code ..=}, or
	 *                     {@code ...} in the old syntax, if the upper bound is
	 *                     in the range, and {@code ..} otherwise
	 */
	public RustRangePattern(CodeLocation location, RustLiteralPattern low, RustLiteralPattern high,
			String operator) {
		super(location);
		this.low = low;
		this.high = high;
		this.operator = operator;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		CodeLocation location = pp.getLocation();
		SymbolicExpression lower = low == null ? null
				: new BinaryExpression(RustBooleanType.getInstance(), value, low.getConstant(), ComparisonGe.INSTANCE,
						location);
		SymbolicExpression upper = high == null ? null
				: new BinaryExpression(RustBooleanType.getInstance(), value, high.getConstant(),
						operator.equals("..") ? ComparisonLt.INSTANCE : ComparisonLe.INSTANCE, location);
		SymbolicExpression condition = lower == null ? upper : upper == null ? lower : and(lower, upper, location);
		return analysis.smallStepSemantics(state, condition, pp);
	}

	@Override
	public boolean isIrrefutable() {
		return false;
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return List.of();
	}

	@Override
	public String toString() {
		return (low == null ? "" : low) + operator + (high == null ? "" : high);
	}
}
