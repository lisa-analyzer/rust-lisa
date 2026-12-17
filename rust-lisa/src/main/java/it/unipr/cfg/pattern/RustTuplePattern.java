package it.unipr.cfg.pattern;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.Untyped;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A tuple pattern (e.g., {@code (a, 3)}), matching the tuples whose elements
 * match the corresponding patterns.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustTuplePattern extends RustPattern {

	private final List<RustPattern> elements;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 * @param elements the patterns of the elements
	 */
	public RustTuplePattern(CodeLocation location, List<RustPattern> elements) {
		super(location);
		this.elements = elements;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		// the elements of a tuple are the children named after their index
		// (see RustTupleLiteral)
		CodeLocation location = pp.getLocation();
		HeapDereference tuple = new HeapDereference(Untyped.INSTANCE, value, location);
		return matchAll(state,
				i -> new AccessChild(Untyped.INSTANCE, tuple, new Variable(Untyped.INSTANCE, i + "", location),
						location),
				elements, analysis, pp);
	}

	@Override
	public boolean isIrrefutable() {
		return elements.stream().allMatch(RustPattern::isIrrefutable);
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return elements;
	}

	@Override
	public String toString() {
		return "(" + elements.stream().map(Object::toString).collect(Collectors.joining(", "))
				+ (elements.size() == 1 ? ",)" : ")");
	}
}
