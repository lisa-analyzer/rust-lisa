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
 * A pattern that is not supported yet (e.g., a slice pattern, or a path that is
 * not the variant of an enum of the program, like {@code Some(x)}): it matches
 * an unknown set of values, binding the variables of its sub-patterns to
 * unknown values.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustUnknownPattern extends RustPattern {

	private final String text;

	private final List<RustPattern> subPatterns;

	/**
	 * Builds the pattern.
	 *
	 * @param location    the location of the pattern
	 * @param text        the text of the pattern
	 * @param subPatterns the sub-patterns of the pattern
	 */
	public RustUnknownPattern(CodeLocation location, String text, List<RustPattern> subPatterns) {
		super(location);
		this.text = text;
		this.subPatterns = subPatterns;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		return matchUnknown(state, subPatterns, analysis, pp);
	}

	@Override
	public boolean isIrrefutable() {
		return false;
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return subPatterns;
	}

	@Override
	public String toString() {
		return text;
	}
}
