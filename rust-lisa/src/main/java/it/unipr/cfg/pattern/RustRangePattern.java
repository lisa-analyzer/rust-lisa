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
 * A range pattern (e.g., {@code 1...5} or {@code 1..5}), matching the values
 * between its bounds.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustRangePattern extends RustPattern {

	private final RustLiteralPattern low;

	private final RustLiteralPattern high;

	private final boolean inclusive;

	/**
	 * Builds the pattern.
	 *
	 * @param location  the location of the pattern
	 * @param low       the lower bound
	 * @param high      the upper bound
	 * @param inclusive whether the upper bound is included in the range
	 */
	public RustRangePattern(CodeLocation location, RustLiteralPattern low, RustLiteralPattern high,
			boolean inclusive) {
		super(location);
		this.low = low;
		this.high = high;
		this.inclusive = inclusive;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		CodeLocation location = pp.getLocation();
		BinaryExpression lower = new BinaryExpression(RustBooleanType.getInstance(), value, low.getConstant(),
				ComparisonGe.INSTANCE, location);
		BinaryExpression upper = new BinaryExpression(RustBooleanType.getInstance(), value, high.getConstant(),
				inclusive ? ComparisonLe.INSTANCE : ComparisonLt.INSTANCE, location);
		return analysis.smallStepSemantics(state, and(lower, upper, location), pp);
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
		return low + (inclusive ? "..." : "..") + high;
	}
}
