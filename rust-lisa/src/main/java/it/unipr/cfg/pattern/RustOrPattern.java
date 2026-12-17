package it.unipr.cfg.pattern;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A pattern with alternatives (e.g., {@code 1 | 2}), matching the values that
 * match any of them.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustOrPattern extends RustPattern {

	private final List<RustPattern> alternatives;

	/**
	 * Builds the pattern.
	 *
	 * @param location     the location of the pattern
	 * @param alternatives the alternatives
	 */
	public RustOrPattern(CodeLocation location, List<RustPattern> alternatives) {
		super(location);
		this.alternatives = alternatives;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		// the variables are bound as in any of the alternatives, and the value
		// matches if any of their conditions holds
		AnalysisState<A> result = state.bottomExecution();
		for (RustPattern alternative : alternatives)
			result = result.lub(alternative.match(state, value, analysis, pp));
		return anyOf(result, analysis, pp);
	}

	@Override
	public boolean isIrrefutable() {
		return alternatives.stream().anyMatch(RustPattern::isIrrefutable);
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return alternatives;
	}

	@Override
	public String toString() {
		return alternatives.stream().map(Object::toString).collect(Collectors.joining(" | "));
	}
}
