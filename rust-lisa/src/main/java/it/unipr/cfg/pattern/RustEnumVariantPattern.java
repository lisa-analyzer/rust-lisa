package it.unipr.cfg.pattern;

import it.unipr.cfg.expression.literal.RustEnumLiteral;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.cfg.type.numeric.integer.signed.RustIsizeType;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonEq;
import it.unive.lisa.type.Type;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The pattern of a variant of an enum (e.g., {@code WebEvent::PageLoad},
 * {@code WebEvent::KeyPress(c)} or {@code WebEvent::Click { x, y }}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustEnumVariantPattern extends RustPattern {

	private final Type enumType;

	private final String variant;

	private final List<String> fields;

	private final List<RustPattern> patterns;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 * @param enumType the type of the enum
	 * @param variant  the name of the variant
	 * @param fields   the names of the fields of a struct variant, or
	 *                     {@code null} for the other variants
	 * @param patterns the patterns of the fields of the variant
	 */
	public RustEnumVariantPattern(CodeLocation location, Type enumType, String variant, List<String> fields,
			List<RustPattern> patterns) {
		super(location);
		this.enumType = enumType;
		this.variant = variant;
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
		int index = enumType instanceof RustEnumType ? ((RustEnumType) enumType).getUnit().getVariantIndex(variant)
				: -1;
		if (index < 0)
			return matchUnknown(state, patterns, analysis, pp);

		// the value matches if it is of the variant (see RustEnumLiteral), and
		// its elements or fields match the patterns
		CodeLocation location = pp.getLocation();
		HeapDereference memory = new HeapDereference(enumType, value, location);
		SymbolicExpression ofVariant = new BinaryExpression(RustBooleanType.getInstance(),
				RustEnumLiteral.variant(memory, location),
				new Constant(RustIsizeType.getInstance(), index, location), ComparisonEq.INSTANCE, location);
		AnalysisState<A> matched = matchAll(state,
				i -> RustEnumLiteral.child(memory, fields != null ? fields.get(i) : i + "", fields != null, location),
				patterns, analysis, pp);

		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression condition : matched.getExecutionExpressions())
			result = result.lub(analysis.smallStepSemantics(matched, and(ofVariant, condition, location), pp));
		return result;
	}

	@Override
	public boolean isIrrefutable() {
		return false;
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return patterns;
	}

	@Override
	public String toString() {
		String name = enumType + "::" + variant;
		if (fields != null)
			return name + " { " + IntStream.range(0, fields.size())
					.mapToObj(i -> fields.get(i) + ": " + patterns.get(i)).collect(Collectors.joining(", ")) + " }";
		if (!patterns.isEmpty())
			return name + "(" + patterns.stream().map(Object::toString).collect(Collectors.joining(", ")) + ")";
		return name;
	}
}
