package it.unipr.cfg.pattern;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.type.Untyped;
import java.util.List;

/**
 * A reference pattern (e.g., {@code &x} or {@code &mut (a, b)}), matching the
 * references to the values matching the pattern after {@code &}.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustReferencePattern extends RustPattern {

	private final RustPattern pointed;

	private final boolean mutable;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 * @param pointed  the pattern of the referenced value
	 * @param mutable  whether the reference is mutable
	 */
	public RustReferencePattern(CodeLocation location, RustPattern pointed, boolean mutable) {
		super(location);
		this.pointed = pointed;
		this.mutable = mutable;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		HeapDereference deref = new HeapDereference(Untyped.INSTANCE, value, pp.getLocation());
		return matchAll(state, i -> deref, List.of(pointed), analysis, pp);
	}

	@Override
	public boolean isIrrefutable() {
		return pointed.isIrrefutable();
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return List.of(pointed);
	}

	@Override
	public String toString() {
		return (mutable ? "&mut " : "&") + pointed;
	}
}
