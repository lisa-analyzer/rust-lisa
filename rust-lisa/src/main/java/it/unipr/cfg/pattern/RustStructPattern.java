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
import it.unive.lisa.symbolic.value.GlobalVariable;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A struct pattern (e.g., {@code Point { x, y: 0 }}), matching the structs
 * whose fields match the corresponding patterns.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustStructPattern extends RustPattern {

	private final Type struct;

	private final List<String> fields;

	private final List<RustPattern> patterns;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 * @param struct   the type of the struct
	 * @param fields   the names of the fields
	 * @param patterns the patterns of the fields
	 */
	public RustStructPattern(CodeLocation location, Type struct, List<String> fields, List<RustPattern> patterns) {
		super(location);
		this.struct = struct;
		this.fields = fields;
		this.patterns = patterns;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		// the fields of a struct are the children named after their global
		// (see RustStructLiteral)
		CodeLocation location = pp.getLocation();
		HeapDereference container = new HeapDereference(struct, value, location);
		return matchAll(state,
				i -> new AccessChild(Untyped.INSTANCE, container,
						new GlobalVariable(Untyped.INSTANCE, fields.get(i), location), location),
				patterns, analysis, pp);
	}

	@Override
	public boolean isIrrefutable() {
		return patterns.stream().allMatch(RustPattern::isIrrefutable);
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return patterns;
	}

	@Override
	public String toString() {
		return struct + " { " + IntStream.range(0, fields.size()).mapToObj(i -> fields.get(i) + ": " + patterns.get(i))
				.collect(Collectors.joining(", ")) + " }";
	}
}
