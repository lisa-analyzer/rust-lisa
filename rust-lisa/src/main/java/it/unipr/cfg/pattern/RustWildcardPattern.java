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

/**
 * The pattern {@code _}, matching any value without binding it.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustWildcardPattern extends RustPattern {

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 */
	public RustWildcardPattern(CodeLocation location) {
		super(location);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		return analysis.smallStepSemantics(state, always(pp.getLocation()), pp);
	}

	@Override
	public boolean isIrrefutable() {
		return true;
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return List.of();
	}

	@Override
	public String toString() {
		return "_";
	}
}
