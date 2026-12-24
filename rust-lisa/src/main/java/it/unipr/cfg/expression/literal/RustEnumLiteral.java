package it.unipr.cfg.expression.literal;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.RustTupleType;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.cfg.type.composite.enums.RustEnumVariant;
import it.unipr.cfg.type.numeric.integer.signed.RustIsizeType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.NaryExpression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.heap.MemoryAllocation;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.GlobalVariable;
import it.unive.lisa.symbolic.value.Identifier;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Rust enum literal: a value of a variant of an enum (e.g., {@code Color::Red},
 * {@code Shape::Rect(2, 3)} or {@code Shape::Named { w: 2, h: 3 }}). Its memory
 * holds the index of the variant (see
 * {@link #variant(HeapDereference, CodeLocation)}), and the values of the
 * variant: the elements of a tuple variant are the children named after their
 * index, as the ones of a tuple, and the fields of a struct variant are the
 * children named after their field, as the ones of a struct.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustEnumLiteral extends NaryExpression {

	/**
	 * The name of the child holding the index of the variant of an enum value.
	 */
	public static final String VARIANT = "RUSTLISA_VARIANT";

	private final String variant;

	private final String[] fields;

	/**
	 * Builds the literal.
	 *
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param type     the enum
	 * @param variant  the name of the variant
	 * @param fields   the fields of a struct variant, or {@code null} for the
	 *                     other variants
	 * @param values   the values of the elements or of the fields of the
	 *                     variant
	 */
	public RustEnumLiteral(CFG cfg, CodeLocation location, RustEnumType type, String variant, String[] fields,
			Expression... values) {
		super(cfg, location, type + "::" + variant, type, values);
		this.variant = variant;
		this.fields = fields;
	}

	/**
	 * Yields the child of the memory of an enum value holding the index of its
	 * variant.
	 *
	 * @param value    the memory of the enum value
	 * @param location the location of the access
	 *
	 * @return the child
	 */
	public static AccessChild variant(HeapDereference value, CodeLocation location) {
		return new AccessChild(RustIsizeType.getInstance(), value,
				new Variable(RustIsizeType.getInstance(), VARIANT, location), location);
	}

	/**
	 * Yields the child of the memory of an enum value holding the element of a
	 * tuple variant, or the field of a struct variant, with the given name.
	 *
	 * @param value    the memory of the enum value
	 * @param name     the index of the element, or the name of the field
	 * @param struct   whether the variant is a struct one
	 * @param location the location of the access
	 *
	 * @return the child
	 */
	public static AccessChild child(HeapDereference value, String name, boolean struct, CodeLocation location) {
		Identifier child = struct ? new GlobalVariable(Untyped.INSTANCE, name, location)
				: new Variable(Untyped.INSTANCE, name, location);
		return new AccessChild(Untyped.INSTANCE, value, child, location);
	}

	@Override
	public String toString() {
		String name = getStaticType() + "::" + variant;
		Expression[] values = getSubExpressions();
		if (fields != null)
			return name + " { " + IntStream.range(0, values.length).mapToObj(i -> fields[i] + ": " + values[i])
					.collect(Collectors.joining(", ")) + " }";
		if (values.length > 0)
			return name + "(" + Arrays.stream(values).map(Object::toString).collect(Collectors.joining(", ")) + ")";
		return name;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		CodeLocation location = getLocation();
		RustEnumType type = (RustEnumType) getStaticType();
		Constant index = new Constant(RustIsizeType.getInstance(), type.getUnit().getVariantIndex(variant),
				location);

		MemoryAllocation allocation = new MemoryAllocation(type, location, true);
		AnalysisState<A> allocated = analysis.smallStepSemantics(state, allocation, this);

		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression container : allocated.getExecutionExpressions()) {
			HeapReference ref = new HeapReference(new ReferenceType(type), container, location);
			HeapDereference deref = new HeapDereference(type, ref, location);

			AnalysisState<A> current = assign(allocated, variant(deref, location), index, analysis, this);
			for (int i = 0; i < params.length; i++) {
				AccessChild child = child(deref, fields != null ? fields[i] : i + "", fields != null, location);
				// a literal without a suffix has the declared type of the
				// payload (e.g., 2.5 in Shape::Circle(2.5) with Circle(f32))
				Type declared = payloadType(type.getUnit().getVariant(variant), i);
				AnalysisState<A> tmp = state.bottomExecution();
				for (SymbolicExpression value : params[i])
					tmp = tmp.lub(assign(current, child, RustTyper.typeLiterals(value, declared), analysis, this));
				current = tmp;
			}

			result = result.lub(analysis.smallStepSemantics(current, ref, this));
		}
		return result;
	}

	/**
	 * Yields the declared type of the payload of the given variant at the given
	 * position (e.g., {@code f32} in {@code Circle(f32)}), or {@link Untyped}
	 * if it is not known.
	 */
	private Type payloadType(
			RustEnumVariant declared,
			int i) {
		if (declared instanceof RustTupleType tuple && fields == null && i < tuple.getTypes().size())
			return tuple.getTypes().get(i);
		if (declared instanceof RustStructType struct && fields != null)
			for (Global field : struct.getUnit().getInstanceGlobals(false))
				if (field.getName().equals(fields[i]))
					return field.getStaticType();
		return Untyped.INSTANCE;
	}

	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> assign(
			AnalysisState<A> state,
			AccessChild child,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		AnalysisState<A> accessed = analysis.smallStepSemantics(state, child, pp);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression identifier : accessed.getExecutionExpressions())
			result = result.lub(analysis.assign(state, identifier, value, pp));
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		RustEnumLiteral other = (RustEnumLiteral) o;
		int cmp = variant.compareTo(other.variant);
		if (cmp != 0)
			return cmp;
		return Arrays.compare(fields, other.fields);
	}
}
