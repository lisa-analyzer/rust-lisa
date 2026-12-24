package it.unipr.cfg.expression;

import it.unipr.cfg.expression.binary.RustRangeExpression;
import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustRangeType;
import it.unipr.cfg.type.composite.RustRangeType.Kind;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.numeric.integer.unsigned.RustUsizeType;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.cfg.type.primitive.RustCharType;
import it.unipr.frontend.RustFrontend;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonGe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLe;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonLt;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The call to {@code next()} on the iterator of a {@code for} loop (e.g.,
 * {@code for e in w { ... }}, where the iterator is a copy of {@code w}). The
 * iterator of an array of numbers, booleans or characters (e.g.,
 * {@code w: [i32; 3]}) yields its elements, so that the result is any of them
 * (e.g., {@code e} is in {@code [1, 3]} with {@code w = [1, 2, 3]}), and the
 * one of a range of integers or of characters (e.g., {@code a..b}) yields the
 * values from its start to the one before its end (e.g., {@code i} is in
 * {@code [0, 9]} in {@code for i in 0..10}), or to its end if the range is
 * inclusive (e.g., {@code i} is in {@code [0, 10]} in {@code for i in 0..=10}),
 * or the values from its start if it has no end (e.g., {@code i} is at least
 * {@code 5} in {@code for i in 5..}, as an overflow, that panics in debug
 * builds, is not modeled), while the end of the sequence (i.e., {@code None})
 * is the false branch of the guard of the loop, that is always feasible. The
 * call is otherwise resolved as any other one (e.g., the {@code next()} of an
 * iterator implemented in the crate, the one of an array of structs, whose
 * copies do not keep their elements, or the one of a range that is surely
 * empty, e.g., {@code 5..3} or {@code 5..=3}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustNextCall extends UnresolvedCall {

	/**
	 * Builds the call.
	 *
	 * @param cfg      the cfg that this call belongs to
	 * @param location the location where this call is defined
	 * @param iterator the iterator of the loop
	 */
	public RustNextCall(CFG cfg, CodeLocation location, Expression iterator) {
		super(cfg, location, CallType.INSTANCE, "", "next", RustFrontend.EVALUATION_ORDER, Untyped.INSTANCE,
				iterator);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression iterator : params[0]) {
			Type value = valueOf(analysis.getRuntimeTypesOf(state, iterator, this));
			AnalysisState<A> next = null;
			if (value instanceof RustArrayType && ((RustArrayType) value).getLength() > 0)
				next = elements(analysis, state, iterator, (RustArrayType) value);
			else if (value instanceof RustRangeType)
				next = rangeValues(analysis, state, iterator, (RustRangeType) value);
			if (next == null || next.getExecutionState().isBottom())
				return super.forwardSemanticsAux(interprocedural, state, params, expressions);
			result = result.lub(next);
		}

		return result;
	}

	/**
	 * Yields the elements of an array of numbers, booleans or characters, or
	 * {@code null} if some of them might be another value.
	 */
	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> elements(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression iterator,
			RustArrayType array)
			throws SemanticException {
		AnalysisState<A> result = state.bottomExecution();
		for (int i = 0; i < array.getLength(); i++) {
			Constant index = new Constant(RustUsizeType.getInstance(), i, getLocation());
			AccessChild element = new AccessChild(Untyped.INSTANCE,
					new HeapDereference(array.getInnerType(), iterator, getLocation()), index, getLocation());
			AnalysisState<A> read = analysis.smallStepSemantics(state, element, this);
			for (SymbolicExpression value : read.getExecutionExpressions()) {
				Set<Type> types = analysis.getRuntimeTypesOf(read, value, this);
				if (types.isEmpty() || !types.stream().allMatch(RustNextCall::isScalar))
					return null;
			}
			result = result.lub(read);
		}

		return result;
	}

	/**
	 * Yields the values of a range, that is, a value of the type of its bounds
	 * that is not below the start and that is below the end, or not above it if
	 * the range is inclusive, or with no other limit if the range has no end
	 * (bottom if there is none), or {@code null} if the bounds might not be
	 * integers or characters.
	 */
	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> rangeValues(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression iterator,
			RustRangeType range)
			throws SemanticException {
		HeapDereference deref = new HeapDereference(range, iterator, getLocation());
		AnalysisState<A> starts = analysis.smallStepSemantics(state, field(deref, RustRangeExpression.START), this);
		boolean hasEnd = range.getKind() != Kind.RANGE_FROM;
		AnalysisState<A> ends = hasEnd
				? analysis.smallStepSemantics(state, field(deref, RustRangeExpression.END), this)
				: null;

		// the bounds have the same type, which is an integer one, or char
		Set<Type> types = new HashSet<>();
		for (AnalysisState<A> bounds : hasEnd ? List.of(starts, ends) : List.of(starts))
			for (SymbolicExpression bound : bounds.getExecutionExpressions())
				for (Type type : analysis.getRuntimeTypesOf(bounds, bound, this))
					if (type.isNumericType() && type.asNumericType().isIntegral() || type instanceof RustCharType)
						types.add(type);
		if (types.isEmpty())
			return null;

		Variable meta = new Variable(Untyped.INSTANCE, "call_ret_value@" + getLocation(), getLocation());
		getMetaVariables().add(meta);
		AnalysisState<A> result = state.bottomExecution();
		for (Type type : types)
			for (SymbolicExpression start : starts.getExecutionExpressions()) {
				AnalysisState<A> from = analysis.assign(state, meta, new PushAny(type, getLocation()), this);
				from = analysis.assume(from, new BinaryExpression(RustBooleanType.getInstance(), meta, start,
						ComparisonGe.INSTANCE, getLocation()), this, this);
				if (!hasEnd)
					result = result.lub(analysis.smallStepSemantics(from, meta, this));
				else
					for (SymbolicExpression end : ends.getExecutionExpressions()) {
						AnalysisState<A> value = analysis.assume(from,
								new BinaryExpression(RustBooleanType.getInstance(), meta, end,
										range.getKind() == Kind.RANGE_INCLUSIVE ? ComparisonLe.INSTANCE
												: ComparisonLt.INSTANCE,
										getLocation()),
								this, this);
						result = result.lub(analysis.smallStepSemantics(value, meta, this));
					}
			}

		return result;
	}

	/**
	 * Yields the access to a field of a range.
	 */
	private AccessChild field(HeapDereference range, String name) {
		return new AccessChild(Untyped.INSTANCE, range, new Variable(Untyped.INSTANCE, name, getLocation()),
				getLocation());
	}

	/**
	 * Yields whether a value of the given type is stored in the cell of an
	 * element, rather than pointed to by it.
	 * 
	 * @param type the type
	 * 
	 * @return whether {@code type} is a numeric, boolean or character type
	 */
	private static boolean isScalar(Type type) {
		return type.isNumericType() || type.isBooleanType() || type instanceof RustCharType;
	}

	/**
	 * Yields the type of the array, or of the range, that an iterator is a copy
	 * of, if all its runtime types are the same one.
	 *
	 * @param types the runtime types of the iterator
	 *
	 * @return the array or range type, or {@code null} if the iterator might be
	 *             another value
	 */
	private static Type valueOf(Set<Type> types) {
		Type result = null;
		for (Type type : types) {
			// the value of an array is a pointer to its memory, while a Rust
			// reference to it (e.g., for e in &w) yields references
			Type value = type instanceof ReferenceType && !(type instanceof RustReferenceType)
					? ((ReferenceType) type).getInnerType()
					: type;
			if (!(value instanceof RustArrayType || value instanceof RustRangeType)
					|| (result != null && !result.equals(value)))
				return null;
			result = value;
		}

		return result;
	}
}
